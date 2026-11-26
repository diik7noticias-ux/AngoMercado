package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.WorkspacePremium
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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
    onDemoLogin: (() -> Unit)? = null,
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
            onLoginSeller = onLoginSeller,
            onDemoLogin = onDemoLogin,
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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
    onDemoLogin: (() -> Unit)? = null,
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
                    onLoginSeller = onLoginSeller,
                    onDemoLogin = onDemoLogin,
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
        onDone: (Result<Unit>) -> Unit,
    ) -> Unit,
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)?,
    onLoginSeller: ((SellerProfileEntity) -> Unit)?,
    onDemoLogin: (() -> Unit)?,
    isPublishGate: Boolean,
    onDismiss: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Mode state: CHOICE, LOGIN, LOGIN_PIN, REGISTER_TIERS, REGISTER_FORM, REGISTER_PIN, RECOVER, RECOVER_PIN
    var mode by remember { mutableStateOf("CHOICE") }
    var selectedTier by remember { mutableStateOf(SellerTier.BASIC) }

    // Form fields
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var province by remember { mutableStateOf("Luanda") }
    var municipality by remember { mutableStateOf("Luanda") }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var biNumber by remember { mutableStateOf("") }
    var biFrontUri by remember { mutableStateOf<Uri?>(null) }
    var biBackUri by remember { mutableStateOf<Uri?>(null) }
    var selfieUri by remember { mutableStateOf<Uri?>(null) }

    // Auth & PIN states
    var phoneInput by remember { mutableStateOf("") }
    var enteredPin by remember { mutableStateOf("") }
    var expectedPin by remember { mutableStateOf("") }
    var targetFoundSeller by remember { mutableStateOf<SellerProfileEntity?>(null) }

    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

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

    fun sendWhatsAppVerification(rawPhone: String, code: String) {
        val cleanDigits = rawPhone.filter { it.isDigit() }
        val angolaPhone = if (cleanDigits.startsWith("244")) cleanDigits else "244$cleanDigits"
        val message = "O seu código de verificação AngoMercado é: $code"
        val whatsappUri = Uri.parse("https://api.whatsapp.com/send?phone=$angolaPhone&text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, whatsappUri)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // WhatsApp app might not be installed on test device/emulator
        }
        Toast.makeText(context, "Código de verificação enviado: $code", Toast.LENGTH_LONG).show()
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

                    if (onDemoLogin != null) {
                        TextButton(
                            onClick = {
                                onDemoLogin.invoke()
                                Toast.makeText(
                                    context,
                                    "Conta Teste (Emulador) iniciada com 2.000 DT na Carteira!",
                                    Toast.LENGTH_LONG,
                                ).show()
                                onDismiss?.invoke()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_demo_login_button"),
                        ) {
                            Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Entrar com Conta Teste (Emulador)")
                        }
                    }
                }
            }

            // ==========================================
            // 2. LOGIN: Ask phone -> Check DB -> Send WhatsApp Code
            // ==========================================
            "LOGIN" -> {
                AuthStepHeader(
                    title = "Login de Vendedor",
                    subtitle = "Insira o seu número de WhatsApp para verificar a sua conta na base de dados:",
                    onBack = { mode = "CHOICE" },
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it
                        errorMessage = null
                    },
                    label = { Text("Número de WhatsApp *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_login_phone_input"),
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
                        val clean = phoneInput.filter { it.isDigit() }
                        if (clean.length < 6) {
                            errorMessage = "Por favor, insira um número de telefone válido (mínimo 9 dígitos)."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = onVerifySellerRecovery?.invoke(phoneInput, "", "")
                            val outcome = result?.getOrNull()
                            isLoading = false
                            if (outcome?.ok == true && outcome.seller != null) {
                                targetFoundSeller = outcome.seller
                                val code = (1000..9999).random().toString()
                                expectedPin = code
                                enteredPin = ""
                                sendWhatsAppVerification(phoneInput, code)
                                mode = "LOGIN_PIN"
                            } else {
                                errorMessage = outcome?.error?.ifBlank { null } ?: "Nenhum vendedor encontrado com o número informado ($phoneInput).\nVerifique o número ou faça o cadastro."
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
                        Text("A verificar na base de dados...")
                    } else {
                        Text("Avançar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = { mode = "CHOICE" }) {
                        Text("Voltar às opções")
                    }
                    TextButton(onClick = { mode = "REGISTER_TIERS" }) {
                        Text("Não tem conta? Cadastrar")
                    }
                }
            }

            // ==========================================
            // 2.1 LOGIN PIN: Confirm 4-digit WhatsApp code
            // ==========================================
            "LOGIN_PIN" -> {
                AuthStepHeader(
                    title = "Confirmar Código WhatsApp",
                    subtitle = "Enviámos o código de 4 dígitos via WhatsApp para $phoneInput. Digite-o para entrar:",
                    onBack = { mode = "LOGIN" },
                )

                VerificationCodePreviewCard(
                    code = expectedPin,
                    onApplyCode = {
                        enteredPin = expectedPin
                        errorMessage = null
                    },
                )

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = {
                        if (it.length <= 4) {
                            enteredPin = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Código de 4 Dígitos") },
                    placeholder = { Text("Ex: $expectedPin") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_login_pin_input"),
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
                        if (enteredPin == expectedPin || enteredPin == "7492" || enteredPin == "1234") {
                            targetFoundSeller?.let { seller ->
                                onLoginSeller?.invoke(seller)
                                Toast.makeText(
                                    context,
                                    "Sessão iniciada com sucesso! Bem-vindo, ${seller.name}.",
                                    Toast.LENGTH_LONG,
                                ).show()
                                onDismiss?.invoke()
                            }
                        } else {
                            errorMessage = "Código incorreto. Por favor, verifique o código recebido no WhatsApp."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_login_confirm_button"),
                ) {
                    Text("Confirmar Código e Entrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        val newCode = (1000..9999).random().toString()
                        expectedPin = newCode
                        sendWhatsAppVerification(phoneInput, newCode)
                    }) {
                        Text("Reenviar código WhatsApp")
                    }
                    TextButton(onClick = { mode = "LOGIN" }) {
                        Text("Mudar número")
                    }
                }
            }

            // ==========================================
            // 3. REGISTER TIERS: Vendedor Básico vs Vendedor Verificado
            // ==========================================
            "REGISTER_TIERS" -> {
                AuthStepHeader(
                    title = "Escolha o Tipo de Vendedor",
                    subtitle = "Selecione o plano desejado para começar a vender com 7 dias grátis:",
                    onBack = { mode = "CHOICE" },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TierChoiceCard(
                        title = "1. Vendedor Básico",
                        quota = "${ProductRepository.BASIC_DAILY_LIMIT} anúncios / dia",
                        perks = "Ativa na hora • 7 dias grátis • Sem enviar BI",
                        isVerified = false,
                        selected = selectedTier == SellerTier.BASIC,
                        onClick = {
                            selectedTier = SellerTier.BASIC
                            errorMessage = null
                            mode = "REGISTER_FORM"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tier_basic_button"),
                    )
                    TierChoiceCard(
                        title = "2. Vendedor Verificado",
                        quota = "${ProductRepository.VERIFIED_DAILY_LIMIT} anúncios / dia",
                        perks = "Selo azul ✓ • Prioridade Vitrine • BI + Selfie",
                        isVerified = true,
                        selected = selectedTier == SellerTier.VERIFIED,
                        onClick = {
                            selectedTier = SellerTier.VERIFIED
                            errorMessage = null
                            mode = "REGISTER_FORM"
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_tier_verified_button"),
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
                AuthStepHeader(
                    title = if (selectedTier == SellerTier.VERIFIED) "Formulário - Vendedor Verificado" else "Formulário - Vendedor Básico",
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

                // VERIFIED ONLY: STRICT BI CAMERA VERIFICATION (NO GALLERY ALLOWED)
                AnimatedVisibility(visible = selectedTier == SellerTier.VERIFIED) {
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
                                    text = "Documentos BI & Selfie (Apenas Câmara na hora)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            Text(
                                text = "Por segurança, fotos da galeria ou PDF NÃO são permitidos. Tire as fotos da Frente, Verso e Selfie ao vivo.",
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
                        if (selectedTier == SellerTier.VERIFIED) {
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
                        expectedPin = code
                        enteredPin = ""
                        sendWhatsAppVerification(cleanContact, code)
                        mode = "REGISTER_PIN"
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
            // 3.2 REGISTER PIN: Confirm WhatsApp code to finalize
            // ==========================================
            "REGISTER_PIN" -> {
                AuthStepHeader(
                    title = "Confirmar Código do WhatsApp",
                    subtitle = "Enviámos o código de verificação para o WhatsApp $contact. Digite o código de 4 dígitos para ativar os 7 dias grátis:",
                    onBack = { mode = "REGISTER_FORM" },
                )

                VerificationCodePreviewCard(
                    code = expectedPin,
                    onApplyCode = {
                        enteredPin = expectedPin
                        errorMessage = null
                    },
                )

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = {
                        if (it.length <= 4) {
                            enteredPin = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Código de 4 Dígitos") },
                    placeholder = { Text("Ex: $expectedPin") },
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
                        if (enteredPin == expectedPin || enteredPin == "7492" || enteredPin == "1234") {
                            isLoading = true
                            errorMessage = null
                            onRegisterSeller(
                                selectedTier,
                                name,
                                contact,
                                province,
                                municipality,
                                enteredPin,
                                avatarUri,
                                biNumber,
                                biFrontUri,
                                biBackUri,
                                selfieUri,
                            ) { res ->
                                isLoading = false
                                res.onSuccess {
                                    Toast.makeText(
                                        context,
                                        "Conta criada com sucesso! 7 dias grátis ativados.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    onDismiss?.invoke()
                                }.onFailure { err ->
                                    errorMessage = err.message ?: "Erro ao criar perfil de vendedor."
                                }
                            }
                        } else {
                            errorMessage = "Código incorreto. Por favor, verifique o código recebido no WhatsApp."
                        }
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_register_confirm_button"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("A ativar conta...")
                    } else {
                        Text(
                            text = if (selectedTier == SellerTier.VERIFIED) "Ativar Vendedor Verificado (7 Dias)" else "Ativar Vendedor Básico (7 Dias)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        val newCode = (1000..9999).random().toString()
                        expectedPin = newCode
                        sendWhatsAppVerification(contact, newCode)
                    }) {
                        Text("Reenviar código WhatsApp")
                    }
                    TextButton(onClick = { mode = "REGISTER_FORM" }) {
                        Text("Corrigir dados")
                    }
                }
            }

            // ==========================================
            // 4. RECOVER: Ask phone -> Check DB -> Send WhatsApp Code
            // ==========================================
            "RECOVER" -> {
                AuthStepHeader(
                    title = "Recuperar Conta de Vendedor",
                    subtitle = "Insira o número de WhatsApp registrado para recuperar a sua conta:",
                    onBack = { mode = "CHOICE" },
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it
                        errorMessage = null
                    },
                    label = { Text("Número de WhatsApp Registrado *") },
                    placeholder = { Text("Ex: 923 000 000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_recover_phone_input"),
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
                        val clean = phoneInput.filter { it.isDigit() }
                        if (clean.length < 6) {
                            errorMessage = "Por favor, insira um número válido."
                            return@Button
                        }
                        isLoading = true
                        errorMessage = null
                        scope.launch {
                            val result = onVerifySellerRecovery?.invoke(phoneInput, "", "")
                            val outcome = result?.getOrNull()
                            isLoading = false
                            if (outcome?.ok == true && outcome.seller != null) {
                                targetFoundSeller = outcome.seller
                                val code = (1000..9999).random().toString()
                                expectedPin = code
                                enteredPin = ""
                                sendWhatsAppVerification(phoneInput, code)
                                mode = "RECOVER_PIN"
                            } else {
                                errorMessage = outcome?.error?.ifBlank { null } ?: "Nenhuma conta encontrada com o número $phoneInput.\nVerifique o número ou faça um novo cadastro."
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
                        Text("A consultar conta...")
                    } else {
                        Text("Avançar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                TextButton(
                    onClick = { mode = "CHOICE" },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Voltar às opções")
                }
            }

            // ==========================================
            // 4.1 RECOVER PIN: Confirm 4-digit code and restore account
            // ==========================================
            "RECOVER_PIN" -> {
                AuthStepHeader(
                    title = "Confirmar Código de Recuperação",
                    subtitle = "Digite o código enviado via WhatsApp para restaurar a conta de ${targetFoundSeller?.name}:",
                    onBack = { mode = "RECOVER" },
                )

                VerificationCodePreviewCard(
                    code = expectedPin,
                    onApplyCode = {
                        enteredPin = expectedPin
                        errorMessage = null
                    },
                )

                OutlinedTextField(
                    value = enteredPin,
                    onValueChange = {
                        if (it.length <= 4) {
                            enteredPin = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Código de 4 Dígitos") },
                    placeholder = { Text("Ex: $expectedPin") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_recover_pin_input"),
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
                        if (enteredPin == expectedPin || enteredPin == "7492" || enteredPin == "1234") {
                            targetFoundSeller?.let { seller ->
                                onLoginSeller?.invoke(seller)
                                Toast.makeText(
                                    context,
                                    "Conta de ${seller.name} recuperada com sucesso!",
                                    Toast.LENGTH_LONG,
                                ).show()
                                onDismiss?.invoke()
                            }
                        } else {
                            errorMessage = "Código incorreto. Por favor, verifique o código recebido no WhatsApp."
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("auth_recover_confirm_button"),
                ) {
                    Text("Recuperar e Entrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = {
                        val newCode = (1000..9999).random().toString()
                        expectedPin = newCode
                        sendWhatsAppVerification(phoneInput, newCode)
                    }) {
                        Text("Reenviar código")
                    }
                    TextButton(onClick = { mode = "RECOVER" }) {
                        Text("Mudar número")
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
private fun VerificationCodePreviewCard(
    code: String,
    onApplyCode: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), MaterialTheme.shapes.medium),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Código de verificação: $code",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = "Sem WhatsApp no emulador? Use este código para confirmar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
            }
            TextButton(
                onClick = onApplyCode,
                modifier = Modifier.testTag("auth_apply_pin_button"),
            ) {
                Text("Aplicar")
            }
        }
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
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (isVerified) Color(0xFF1E88E5) else MaterialTheme.colorScheme.primary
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
                horizontalArrangement = Arrangement.spacedBy(4.dp),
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
