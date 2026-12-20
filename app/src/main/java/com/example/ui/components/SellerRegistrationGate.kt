package com.example.ui.components

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.AngolaGeography
import com.example.data.SellerProfileEntity
import com.example.data.SellerProfileExtras
import com.example.data.SellerProfileExtrasStore
import com.example.data.SellerRecoverySqlOutcome
import com.example.data.SellerTier
import com.example.ui.theme.iosMono
import com.example.util.InputSanitizer
import java.io.File
import java.time.DateTimeException
import java.time.LocalDate
import java.time.Period
import kotlinx.coroutines.launch

/**
 * Universal authentication & 3-step registration gate for Konexão:
 * 1. Choice screen: Login, Cadastrar, Recuperar Conta
 * 2. Login by phone number with Personal PIN or Master Access Code
 * 3. 3-step Registration (Identidade -> Localização -> Credenciais) ending with Master Access Code popup
 * 4. Account Recovery with Old Phone + Master Access Code -> New Phone -> New PIN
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
 * Modal dialog for authentication triggered by TopBar / Menu / Globe.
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
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1C2574),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.konexao_logo_1796584253779),
                                contentDescription = "Logotipo konexão",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Text(
                            text = "Acesso à konexão",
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

private data class BirthMonthOption(
    val code: String,
    val shortLabel: String,
    val fullLabel: String,
    val maxDays: Int,
)

private val BIRTH_MONTH_OPTIONS = listOf(
    BirthMonthOption("01", "Jan", "Janeiro (01)", 31),
    BirthMonthOption("02", "Fev", "Fevereiro (02)", 29),
    BirthMonthOption("03", "Mar", "Março (03)", 31),
    BirthMonthOption("04", "Abr", "Abril (04)", 30),
    BirthMonthOption("05", "Mai", "Maio (05)", 31),
    BirthMonthOption("06", "Jun", "Junho (06)", 30),
    BirthMonthOption("07", "Jul", "Julho (07)", 31),
    BirthMonthOption("08", "Ago", "Agosto (08)", 31),
    BirthMonthOption("09", "Set", "Setembro (09)", 30),
    BirthMonthOption("10", "Out", "Outubro (10)", 31),
    BirthMonthOption("11", "Nov", "Novembro (11)", 30),
    BirthMonthOption("12", "Dez", "Dezembro (12)", 31),
)

private fun isValidBirthDateParts(dayStr: String, monthCode: String, yearStr: String): Boolean {
    val day = dayStr.toIntOrNull() ?: return false
    val monthOpt = BIRTH_MONTH_OPTIONS.firstOrNull { it.code == monthCode } ?: return false
    val year = yearStr.toIntOrNull() ?: return false
    if (yearStr.length != 4 || year !in 1920..2020) return false
    return day in 1..monthOpt.maxDays
}

private fun calculateAgeYears(dayStr: String, monthCode: String, yearStr: String): Int? {
    if (!isValidBirthDateParts(dayStr, monthCode, yearStr)) return null
    val day = dayStr.toIntOrNull() ?: return null
    val month = monthCode.toIntOrNull() ?: return null
    val year = yearStr.toIntOrNull() ?: return null
    return try {
        val birthDate = LocalDate.of(year, month, day)
        val today = LocalDate.now()
        if (birthDate.isAfter(today)) null else Period.between(birthDate, today).years
    } catch (_: DateTimeException) {
        null
    }
}

private fun suggestNeighborhoodsFor(province: String, municipality: String): List<String> {
    val mun = municipality.trim().lowercase()
    val prov = province.trim().lowercase()
    return when {
        "belas" in mun -> listOf("Kilamba", "Kilamba Central", "Benfica", "Ramiros")
        "talatona" in mun -> listOf("Talatona", "Camama", "Futungo", "Lar do Patriota")
        "viana" in mun -> listOf("Kilamba", "Zango", "Viana Sede", "Estalagem")
        "luanda" in mun || "ingombota" in mun -> listOf("Maianga", "Alvalade", "Ingombota", "Maculusso")
        "cazenga" in mun -> listOf("Hoji-ya-Henda", "Tala Hady", "Cazenga Popular")
        "cacuaco" in mun -> listOf("Sequele", "Cacuaco Sede", "Kikolo")
        "luanda" in prov -> listOf("Kilamba", "Maianga", "Talatona", "Viana")
        "benguela" in prov -> listOf("Praia Morena", "Centro", "Compão", "Lobito Velho")
        "huambo" in prov -> listOf("Cidade Alta", "Benfica", "Santo António")
        "huíla" in prov || "huila" in prov -> listOf("Comercial", "Mitcha", "Laureanos")
        else -> listOf("Centro", "Bairro Azul", "Bairro Novo")
    }
}

private fun formatBirthDateParts(dayStr: String, monthCode: String, yearStr: String): String {
    val d = dayStr.filter { it.isDigit() }.padStart(2, '0')
    val m = monthCode.filter { it.isDigit() }.padStart(2, '0')
    val y = yearStr.filter { it.isDigit() }
    return "$d/$m/$y"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

    // Mode state: CHOICE, LOGIN, REGISTER_STEP_1, REGISTER_STEP_2, REGISTER_STEP_3, REGISTER_SUCCESS_CODE, RECOVER, RECOVER_NEW_PHONE, RECOVER_NEW_PIN
    var mode by remember { mutableStateOf("CHOICE") }
    var selectedTier by remember { mutableStateOf(SellerTier.BASIC) }
    var showAccountTypeDialog by remember { mutableStateOf(false) }

    // Login mode: PIN or ACCESS_CODE
    var loginMode by remember { mutableStateOf("PIN") }

    // Step 1 (Identidade) fields
    var avatarUri by remember { mutableStateOf<Uri?>(null) }
    var fullName by remember { mutableStateOf("") }
    var birthDay by remember { mutableStateOf("") }
    var birthMonthCode by remember { mutableStateOf("") }
    var birthYear by remember { mutableStateOf("") }
    var birthMonthExpanded by remember { mutableStateOf(false) }
    var gender by remember { mutableStateOf("") }
    var maritalStatus by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("") }
    var companyNif by remember { mutableStateOf("") }
    var companyDocUri by remember { mutableStateOf<Uri?>(null) }

    // Step 2 (Localização) fields
    var country by remember { mutableStateOf("Angola") }
    var province by remember { mutableStateOf("Luanda") }
    var municipality by remember { mutableStateOf("Ingombota") }
    var neighborhood by remember { mutableStateOf("") }

    // Step 3 (Credenciais) fields
    var contact by remember { mutableStateOf("") }
    var confirmContact by remember { mutableStateOf("") }
    var personalPin by remember { mutableStateOf("") }
    var confirmPersonalPin by remember { mutableStateOf("") }
    var showPersonalPin by remember { mutableStateOf(false) }

    // Login & Recovery fields
    var phoneInput by remember { mutableStateOf("") }
    var loginPinInput by remember { mutableStateOf("") }
    var showLoginPin by remember { mutableStateOf(false) }
    var accessCodeInput by remember { mutableStateOf("") }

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
        errorMessage = null
        when (mode) {
            "REGISTER_STEP_3" -> mode = "REGISTER_STEP_2"
            "REGISTER_STEP_2" -> mode = "REGISTER_STEP_1"
            "REGISTER_STEP_1" -> mode = "CHOICE"
            "REGISTER_SUCCESS_CODE" -> {
                registeredSellerEntity?.let { onLoginSeller?.invoke(it) }
                onDismiss?.invoke()
            }
            "RECOVER_NEW_PIN" -> mode = "RECOVER_NEW_PHONE"
            "RECOVER_NEW_PHONE" -> mode = "RECOVER"
            "LOGIN", "RECOVER" -> mode = "CHOICE"
            else -> onDismiss?.invoke()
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
                "COMPANY_DOC" -> companyDocUri = pair.second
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
            avatarUri = uri
            errorMessage = null
        }
    }

    var showAvatarSourceMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (mode) {
            // ==========================================
            // 1. CHOICE SCREEN
            // ==========================================
            "CHOICE" -> {
                AuthFormCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.size(60.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPublishGate) Icons.Outlined.Storefront else Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isPublishGate) "Participe na Konexão" else "Bem-vindo à Konexão",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (isPublishGate) {
                                "Está a navegar em acesso livre. Entre na sua conta ou crie uma gratuitamente para publicar conteúdo."
                            } else {
                                "Conecte-se em toda Angola com segurança. Entre ou crie a sua conta."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                errorMessage = null
                                loginPinInput = ""
                                accessCodeInput = ""
                                loginMode = "PIN"
                                mode = "LOGIN"
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("auth_choice_login_button"),
                        ) {
                            Icon(Icons.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Entrar", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    errorMessage = null
                                    showAccountTypeDialog = true
                                }
                                .testTag("auth_choice_register_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Criar Conta",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            errorMessage = null
                            recoveryOldPhone = ""
                            recoveryAccessCode = ""
                            recoveryNewPhone = ""
                            mode = "RECOVER"
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auth_choice_recover_button"),
                    ) {
                        Icon(Icons.Outlined.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recuperar Conta com Código Master",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }

                    if (onDismiss != null) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = "Continuar a explorar",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 2. LOGIN: PIN or Master Access Code ("Bem-vindo de volta!")
            // ==========================================
            "LOGIN" -> {
                AuthFormCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Bem-vindo de volta!",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Insira os seus dados de acesso para entrar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    // Seletor compacto: PIN Pessoal vs Código Master
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("PIN" to "PIN Pessoal", "ACCESS_CODE" to "Código Master").forEach { (key, label) ->
                                val selected = loginMode == key
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { loginMode = key; errorMessage = null }
                                        .padding(vertical = 8.dp),
                                ) {
                                    Text(
                                        text = label,
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        ValidationErrorBanner(message = errorMessage ?: "")
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "CONTACTO (TELEFONE)", required = false)
                        OutlinedTextField(
                            value = phoneInput,
                            onValueChange = {
                                phoneInput = InputSanitizer.sanitizePhone(it)
                                errorMessage = null
                            },
                            placeholder = { Text("Ex: 923456789") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_login_phone_input"),
                        )
                    }

                    if (loginMode == "PIN") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AuthUppercaseFieldLabel(text = "PIN DE ACESSO (6 A 8 DÍGITOS)", required = false)
                            OutlinedTextField(
                                value = loginPinInput,
                                onValueChange = {
                                    loginPinInput = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN)
                                    errorMessage = null
                                },
                                placeholder = { Text("6 a 8 dígitos") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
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
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AuthUppercaseFieldLabel(text = "CÓDIGO DE ACESSO MASTER", required = false)
                            OutlinedTextField(
                                value = accessCodeInput,
                                onValueChange = {
                                    accessCodeInput = InputSanitizer.clampInput(it, 40)
                                    errorMessage = null
                                },
                                placeholder = { Text("Ex: KNX-XXXX-XXXX") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_login_access_code_input"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                errorMessage = null
                                showAccountTypeDialog = true
                            },
                            modifier = Modifier.testTag("auth_login_create_account_link"),
                        ) {
                            Text(
                                text = "Criar Conta",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        TextButton(
                            onClick = { errorMessage = null; mode = "RECOVER" },
                            modifier = Modifier.testTag("auth_login_forgot_pin_link"),
                        ) {
                            Text(
                                text = "Esqueci o meu PIN",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auth_login_advance_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("A entrar...")
                        } else {
                            Text("Entrar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    TextButton(
                        onClick = { errorMessage = null; mode = "CHOICE" },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Voltar")
                    }
                }
            }

            // ==========================================
            // 3.1 REGISTER STEP 1: Identidade (Pessoal / Comercial)
            // ==========================================
            "REGISTER_STEP_1" -> {
                AuthFormCard {
                    RegistrationStepperBar(currentStep = 1)

                    if (errorMessage != null) {
                        ValidationErrorBanner(message = errorMessage ?: "")
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Passo 1 — Identidade",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = if (selectedTier == SellerTier.COMPANY) {
                                "Conta Comercial • Dados do negócio e responsável"
                            } else {
                                "Conta Pessoal • Quem é você?"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showAccountTypeDialog = true }
                                .testTag("reg_change_account_type_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (selectedTier == SellerTier.COMPANY) Icons.Outlined.Storefront else Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (selectedTier == SellerTier.COMPANY) "Conta Comercial • Alterar" else "Conta Pessoal • Alterar",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }

                    // Avatar Circular Centralizado com Botão de Câmara Sobreposto
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(96.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape)
                                    .clickable { showAvatarSourceMenu = true },
                            ) {
                                if (avatarUri != null) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(avatarUri).crossfade(true).build(),
                                        contentDescription = "Foto selecionada",
                                        contentScale = ContentScale.Crop,
                                        alignment = Alignment.TopCenter,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Person,
                                            contentDescription = "Adicionar foto de perfil",
                                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                                            modifier = Modifier.size(38.dp),
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                shadowElevation = 3.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(34.dp)
                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                    .clip(CircleShape)
                                    .clickable { showAvatarSourceMenu = true },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.CameraAlt,
                                        contentDescription = "Alterar foto de perfil",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = showAvatarSourceMenu,
                                onDismissRequest = { showAvatarSourceMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Escolher da Galeria") },
                                    leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null) },
                                    onClick = {
                                        showAvatarSourceMenu = false
                                        pickAvatarLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Tirar Foto (Câmara)") },
                                    leadingIcon = { Icon(Icons.Outlined.CameraAlt, contentDescription = null) },
                                    onClick = {
                                        showAvatarSourceMenu = false
                                        launchCameraFor("AVATAR")
                                    },
                                )
                            }
                        }

                        Text(
                            text = "Foto de perfil (opcional)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "NOME COMPLETO", required = true)
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it; errorMessage = null },
                            placeholder = { Text("Ex: Ana Paula Mateus") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_full_name_input"),
                        )
                    }

                    // Data de Nascimento em 3 cartões dinâmicos + Status de Idade ao vivo
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuthUppercaseFieldLabel(text = "DATA DE NASCIMENTO / ANIVERSÁRIO", required = true)
                        val selectedMonthOption = BIRTH_MONTH_OPTIONS.firstOrNull { it.code == birthMonthCode }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = birthDay,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(2)
                                    val parsed = digits.toIntOrNull()
                                    birthDay = if (parsed != null && parsed > 31) "31" else digits
                                    errorMessage = null
                                },
                                label = { Text("Dia") },
                                placeholder = { Text("DD") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("reg_birth_day_input"),
                            )

                            ExposedDropdownMenuBox(
                                expanded = birthMonthExpanded,
                                onExpandedChange = { birthMonthExpanded = it },
                                modifier = Modifier.weight(1.25f),
                            ) {
                                OutlinedTextField(
                                    value = selectedMonthOption?.shortLabel.orEmpty(),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Mês") },
                                    placeholder = { Text("Mês") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = authOutlinedTextFieldColors(),
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = birthMonthExpanded)
                                    },
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("reg_birth_month_input"),
                                )
                                ExposedDropdownMenu(
                                    expanded = birthMonthExpanded,
                                    onDismissRequest = { birthMonthExpanded = false },
                                ) {
                                    BIRTH_MONTH_OPTIONS.forEach { monthOpt ->
                                        DropdownMenuItem(
                                            text = { Text(monthOpt.fullLabel) },
                                            onClick = {
                                                birthMonthCode = monthOpt.code
                                                birthMonthExpanded = false
                                                errorMessage = null
                                            },
                                            modifier = Modifier.testTag("reg_birth_month_${monthOpt.code}"),
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = birthYear,
                                onValueChange = { raw ->
                                    birthYear = raw.filter { it.isDigit() }.take(4)
                                    errorMessage = null
                                },
                                label = { Text("Ano") },
                                placeholder = { Text("AAAA") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .testTag("reg_birth_year_input"),
                            )
                        }

                        val computedAge = remember(birthDay, birthMonthCode, birthYear) {
                            calculateAgeYears(birthDay, birthMonthCode, birthYear)
                        }
                        if (computedAge != null) {
                            val isAdult = computedAge >= 18
                            val statusColor = if (isAdult) Color(0xFF047857) else Color(0xFFB45309)
                            val badgeBg = if (isAdult) {
                                Color(0xFF10B981).copy(alpha = 0.12f)
                            } else {
                                Color(0xFFF59E0B).copy(alpha = 0.14f)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = badgeBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, statusColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Status de\nIdade:",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor,
                                    )
                                    Text(
                                        text = if (isAdult) {
                                            "Maior de idade (Adulto) ($computedAge anos)"
                                        } else {
                                            "Menor de idade ($computedAge anos)"
                                        },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = statusColor,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // Género
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuthUppercaseFieldLabel(text = "GÉNERO", required = true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            listOf("Masculino", "Feminino").forEach { option ->
                                val selected = gender == option
                                AuthChoiceOptionCard(
                                    label = option,
                                    selected = selected,
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                                    onClick = { gender = option; errorMessage = null },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("reg_gender_${option.lowercase()}"),
                                )
                            }
                        }
                    }

                    // Estado Civil (Grelha 2x2 com as 4 opções definidas)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuthUppercaseFieldLabel(text = "ESTADO CIVIL", required = true)
                        val maritalRows = remember {
                            listOf(
                                listOf("Solteiro", "Casado"),
                                listOf("Namorando", "Procurando"),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            maritalRows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    pair.forEach { option ->
                                        val selected = maritalStatus == option
                                        AuthChoiceOptionCard(
                                            label = option,
                                            selected = selected,
                                            selectedContainerColor = Color(0xFF10B981),
                                            selectedContentColor = Color.White,
                                            onClick = { maritalStatus = option; errorMessage = null },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("reg_marital_${option.lowercase()}"),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (selectedTier == SellerTier.COMPANY) {
                        HorizontalDivider()
                        Text(
                            text = "DADOS COMERCIAIS",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AuthUppercaseFieldLabel(text = "NOME DA LOJA OU EMPRESA", required = true)
                            OutlinedTextField(
                                value = storeName,
                                onValueChange = { storeName = it; errorMessage = null },
                                placeholder = { Text("Ex: Casa Angola Eletrónica") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_store_name_input"),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AuthUppercaseFieldLabel(text = "NIF (OPCIONAL P/ LOJA)", required = false)
                            OutlinedTextField(
                                value = companyNif,
                                onValueChange = {
                                    companyNif = InputSanitizer.clampInput(it, 30)
                                    errorMessage = null
                                },
                                placeholder = { Text("Ex: 5400000000") },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_company_nif_input"),
                            )
                        }
                        if (companyNif.filter { it.isDigit() }.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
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
                                            text = "Documento da Empresa (Alvará/Certidão)",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                    if (companyDocUri != null) {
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
                                                Text("Foto capturada!", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
                                            }
                                            OutlinedButton(onClick = { launchCameraFor("COMPANY_DOC") }) {
                                                Text("Nova Foto")
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = { launchCameraFor("COMPANY_DOC") },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Tirar Foto do Documento (Câmara)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (fullName.trim().length < 2) {
                                errorMessage = "Insira o seu nome completo."
                                return@Button
                            }
                            if (!isValidBirthDateParts(birthDay, birthMonthCode, birthYear)) {
                                errorMessage = "Selecione uma data de nascimento válida (Dia, Mês e Ano com 4 dígitos)."
                                return@Button
                            }
                            if (gender.isBlank()) {
                                errorMessage = "Selecione o género."
                                return@Button
                            }
                            if (maritalStatus.isBlank()) {
                                errorMessage = "Selecione o estado civil."
                                return@Button
                            }
                            if (selectedTier == SellerTier.COMPANY) {
                                if (storeName.trim().length < 2) {
                                    errorMessage = "Insira o nome da loja ou empresa."
                                    return@Button
                                }
                                val cleanNif = companyNif.filter { it.isDigit() }
                                if (cleanNif.isNotBlank() && cleanNif.length < 8) {
                                    errorMessage = "O NIF deve ter pelo menos 8 dígitos."
                                    return@Button
                                }
                                if (cleanNif.isNotBlank() && companyDocUri == null) {
                                    errorMessage = "Com NIF preenchido, tire uma foto direta do documento oficial com a câmara (ou deixe o NIF em branco para Loja)."
                                    return@Button
                                }
                            }
                            errorMessage = null
                            mode = "REGISTER_STEP_2"
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("reg_step1_next_button"),
                    ) {
                        Text("Avançar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    TextButton(
                        onClick = { errorMessage = null; mode = "CHOICE" },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Voltar")
                    }
                }
            }

            // ==========================================
            // 3.2 REGISTER STEP 2: Localização
            // ==========================================
            "REGISTER_STEP_2" -> {
                val suggestedNeighborhoods = remember(province, municipality) {
                    suggestNeighborhoodsFor(province, municipality)
                }

                AuthFormCard {
                    RegistrationStepperBar(currentStep = 2)

                    if (errorMessage != null) {
                        ValidationErrorBanner(message = errorMessage ?: "")
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Passo 2 — Localização",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Onde você está no mundo?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "1. PAÍS", required = true)
                        OutlinedTextField(
                            value = country,
                            onValueChange = { country = InputSanitizer.clampInput(it, 40); errorMessage = null },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_country_input"),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "2. PROVÍNCIA / ESTADO", required = true)
                        ExposedDropdownMenuBox(
                            expanded = provinceExpanded,
                            onExpandedChange = { provinceExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = province,
                                onValueChange = {},
                                readOnly = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("reg_province_input"),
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
                                            errorMessage = null
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "3. MUNICÍPIO / CONCELHO", required = true)
                        ExposedDropdownMenuBox(
                            expanded = munExpanded,
                            onExpandedChange = { munExpanded = it },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = municipality,
                                onValueChange = { municipality = it; errorMessage = null },
                                shape = RoundedCornerShape(16.dp),
                                colors = authOutlinedTextFieldColors(),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = munExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryEditable)
                                    .fillMaxWidth()
                                    .testTag("reg_municipality_input"),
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
                                            errorMessage = null
                                        },
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuthUppercaseFieldLabel(text = "4. BAIRRO / FREGUESIA", required = true)
                        OutlinedTextField(
                            value = neighborhood,
                            onValueChange = { neighborhood = InputSanitizer.clampInput(it, 60); errorMessage = null },
                            placeholder = { Text("Ex: Maianga, Alvalade, Kilamba") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_neighborhood_input"),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            suggestedNeighborhoods.forEach { suggestion ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            neighborhood = suggestion
                                            errorMessage = null
                                        },
                                ) {
                                    Text(
                                        text = "+ $suggestion",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            if (country.trim().length < 2) {
                                errorMessage = "Informe o país."
                                return@Button
                            }
                            if (province.isBlank()) {
                                errorMessage = "Selecione a província."
                                return@Button
                            }
                            if (municipality.trim().length < 2) {
                                errorMessage = "Informe o município."
                                return@Button
                            }
                            if (neighborhood.trim().length < 2) {
                                errorMessage = "Informe o seu bairro."
                                return@Button
                            }
                            errorMessage = null
                            mode = "REGISTER_STEP_3"
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("reg_step2_next_button"),
                    ) {
                        Text("Avançar", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    TextButton(
                        onClick = { errorMessage = null; mode = "REGISTER_STEP_1" },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Voltar")
                    }
                }
            }

            // ==========================================
            // 3.3 REGISTER STEP 3: Credenciais & Criar Conta
            // ==========================================
            "REGISTER_STEP_3" -> {
                AuthFormCard {
                    RegistrationStepperBar(currentStep = 3)

                    if (errorMessage != null) {
                        ValidationErrorBanner(message = errorMessage ?: "")
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Passo 3 — Credenciais",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Crie a sua chave de acesso",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "NÚMERO DE CONTACTO", required = true)
                        OutlinedTextField(
                            value = contact,
                            onValueChange = {
                                contact = InputSanitizer.sanitizePhone(it)
                                errorMessage = null
                            },
                            placeholder = { Text("Ex: 923456789") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_contact_input"),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "CONFIRMAR CONTACTO", required = true)
                        OutlinedTextField(
                            value = confirmContact,
                            onValueChange = {
                                confirmContact = InputSanitizer.sanitizePhone(it)
                                errorMessage = null
                            },
                            placeholder = { Text("Repita o número de contacto") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_confirm_contact_input"),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "CRIAR PIN DE ACESSO (6 A 8 DÍGITOS)", required = true)
                        OutlinedTextField(
                            value = personalPin,
                            onValueChange = {
                                personalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN)
                                errorMessage = null
                            },
                            placeholder = { Text("6 a 8 dígitos") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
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
                                .testTag("reg_pin_input"),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthUppercaseFieldLabel(text = "CONFIRMAR PIN", required = true)
                        OutlinedTextField(
                            value = confirmPersonalPin,
                            onValueChange = {
                                confirmPersonalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN)
                                errorMessage = null
                            },
                            placeholder = { Text("Repita o PIN (6 a 8 dígitos)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authOutlinedTextFieldColors(),
                            visualTransformation = if (showPersonalPin) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reg_confirm_pin_input"),
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = {
                            val cleanContactDigits = contact.filter { it.isDigit() }
                            val cleanConfirmDigits = confirmContact.filter { it.isDigit() }
                            if (cleanContactDigits.length < 9) {
                                errorMessage = "Insira um número de contacto válido com 9 dígitos."
                                return@Button
                            }
                            if (cleanContactDigits != cleanConfirmDigits) {
                                errorMessage = "Os números de contacto não coincidem."
                                return@Button
                            }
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
                                    selectedTier == SellerTier.COMPANY && cleanNifDigits.length >= 8 && companyDocUri != null -> SellerTier.COMPANY
                                    selectedTier == SellerTier.COMPANY -> SellerTier.STORE
                                    else -> SellerTier.BASIC
                                }
                                val effectiveName = if (selectedTier == SellerTier.COMPANY) {
                                    storeName.trim().ifBlank { fullName.trim() }
                                } else {
                                    fullName.trim()
                                }
                                val profileExtras = SellerProfileExtras(
                                    birthDate = formatBirthDateParts(birthDay, birthMonthCode, birthYear),
                                    gender = gender.trim(),
                                    maritalStatus = maritalStatus.trim(),
                                    country = country.trim().ifBlank { "Angola" },
                                    neighborhood = neighborhood.trim(),
                                    ownerName = fullName.trim(),
                                )
                                SellerProfileExtrasStore.saveForSeller(
                                    context = context,
                                    seller = SellerProfileEntity(
                                        name = effectiveName,
                                        contact = contact.trim(),
                                        originProvince = province.trim(),
                                        originMunicipality = municipality.trim(),
                                        targetProvince = province.trim(),
                                        targetMunicipality = municipality.trim(),
                                    ),
                                    extras = profileExtras,
                                )
                                onRegisterSeller(
                                    effectiveTier,
                                    effectiveName,
                                    contact.trim(),
                                    province.trim(),
                                    municipality.trim(),
                                    personalPin,
                                    avatarUri,
                                    "",
                                    companyDocUri,
                                    null,
                                    null,
                                    "",
                                    companyNif.trim(),
                                ) { res ->
                                    isLoading = false
                                    res.onSuccess { createdSeller ->
                                        SellerProfileExtrasStore.saveForSeller(
                                            context = context,
                                            seller = createdSeller,
                                            extras = profileExtras,
                                        )
                                        registeredSellerEntity = createdSeller
                                        registeredAccessCode = createdSeller.accessCode
                                        mode = "REGISTER_SUCCESS_CODE"
                                    }.onFailure { err ->
                                        errorMessage = err.message ?: "Erro ao criar conta."
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("reg_create_account_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("A criar...")
                        } else {
                            Text("Criar Conta", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }

                    TextButton(
                        onClick = { errorMessage = null; mode = "REGISTER_STEP_2" },
                        enabled = !isLoading,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Voltar")
                    }
                }
            }

            // ==========================================
            // 3.4 REGISTER_SUCCESS_CODE: Popup Código Mestre
            // ==========================================
            "REGISTER_SUCCESS_CODE" -> {
                AuthStepHeader(
                    title = "Registo Concluído com Sucesso!",
                    subtitle = "O seu Código de Acesso Master foi gerado. Guarde-o num local seguro.",
                    onBack = {
                        registeredSellerEntity?.let { onLoginSeller?.invoke(it) }
                        onDismiss?.invoke()
                    },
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
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold).iosMono(),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("reg_success_master_code"),
                        )
                        Text(
                            text = "Guarde este código. Ele permite recuperar a sua conta caso perca o telefone ou o PIN.",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("reg_success_enter_button"),
                ) {
                    Text("Entrar na Conta", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // ==========================================
            // 4. RECOVER: Step 1 • Previous phone & Master Access Code
            // ==========================================
            "RECOVER" -> {
                AuthStepHeader(
                    title = "Recuperar Conta com Código de Acesso",
                    subtitle = "Insira o número de telefone anterior e o seu Código de Acesso Master:",
                    onBack = { errorMessage = null; mode = "CHOICE" },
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

                TextButton(onClick = { errorMessage = null; mode = "CHOICE" }, modifier = Modifier.fillMaxWidth()) { Text("Voltar") }
            }

            // ==========================================
            // 4.1 RECOVER_NEW_PHONE: Step 2 • New phone number
            // ==========================================
            "RECOVER_NEW_PHONE" -> {
                AuthStepHeader(
                    title = "Novo Número de Telefone",
                    subtitle = "Insira o novo número que ficará associado à sua conta:",
                    onBack = { errorMessage = null; mode = "RECOVER" },
                )

                OutlinedTextField(
                    value = recoveryNewPhone,
                    onValueChange = { recoveryNewPhone = InputSanitizer.sanitizePhone(it); errorMessage = null },
                    label = { Text("Novo Número de Telefone *") },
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
                            errorMessage = "Insira um número de telefone válido com 9 dígitos."
                            return@Button
                        }
                        errorMessage = null
                        personalPin = ""
                        confirmPersonalPin = ""
                        mode = "RECOVER_NEW_PIN"
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text("Avançar para Novo PIN", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
            }

            // ==========================================
            // 4.2 RECOVER_NEW_PIN: Step 3 • Set new Personal PIN & complete recovery
            // ==========================================
            "RECOVER_NEW_PIN" -> {
                AuthStepHeader(
                    title = "Definir Novo PIN Pessoal",
                    subtitle = "Crie o novo PIN pessoal (6 a 8 dígitos) para concluir a recuperação.",
                    onBack = { errorMessage = null; mode = "RECOVER_NEW_PHONE" },
                )

                OutlinedTextField(
                    value = personalPin,
                    onValueChange = { personalPin = InputSanitizer.sanitizeDigits(it, InputSanitizer.MAX_SELLER_PIN); errorMessage = null },
                    label = { Text("Novo PIN Pessoal (6 a 8 dígitos) *") },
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

    if (showAccountTypeDialog) {
        AlertDialog(
            onDismissRequest = { showAccountTypeDialog = false },
            title = {
                Text(
                    text = "Tipo de Conta",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Escolha como pretende registar-se para abrir o formulário correspondente:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                selectedTier = SellerTier.BASIC
                                storeName = ""
                                companyNif = ""
                                companyDocUri = null
                                errorMessage = null
                                showAccountTypeDialog = false
                                mode = "REGISTER_STEP_1"
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("reg_popup_personal_option"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Conta Pessoal",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Uso particular, compras, publicações sociais e conexões.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f), MaterialTheme.shapes.medium)
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                selectedTier = SellerTier.COMPANY
                                errorMessage = null
                                showAccountTypeDialog = false
                                mode = "REGISTER_STEP_1"
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("reg_popup_commercial_option"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Conta Comercial",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = "Para lojas, negócios ou empresas (com NIF opcional).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showAccountTypeDialog = false },
                    modifier = Modifier.testTag("reg_popup_cancel_button"),
                ) {
                    Text("Cancelar")
                }
            },
        )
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
private fun AuthFormCard(
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(24.dp),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content,
        )
    }
}

@Composable
private fun RegistrationStepperBar(currentStep: Int) {
    val greenColor = Color(0xFF16A34A)
    val activeColor = MaterialTheme.colorScheme.primary
    val pendingBg = MaterialTheme.colorScheme.surfaceVariant
    val pendingText = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        for (stepIndex in 1..3) {
            val isCompleted = stepIndex < currentStep
            val isActive = stepIndex == currentStep

            Surface(
                shape = CircleShape,
                color = when {
                    isCompleted -> greenColor
                    isActive -> activeColor
                    else -> pendingBg
                },
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Passo $stepIndex concluído",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        Text(
                            text = stepIndex.toString(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isActive) MaterialTheme.colorScheme.onPrimary else pendingText,
                        )
                    }
                }
            }

            if (stepIndex < 3) {
                val connectorDone = stepIndex < currentStep
                Box(
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .width(46.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (connectorDone) greenColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        ),
                )
            }
        }
    }
}

@Composable
private fun AuthUppercaseFieldLabel(
    text: String,
    required: Boolean,
) {
    Text(
        text = buildAnnotatedString {
            append(text)
            if (required) {
                append(" ")
                withStyle(SpanStyle(color = Color(0xFFEF4444))) {
                    append("*")
                }
            }
        },
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
        ),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
    )
}

@Composable
private fun AuthChoiceOptionCard(
    label: String,
    selected: Boolean,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) selectedContainerColor else MaterialTheme.colorScheme.surface,
        modifier = modifier
            .height(48.dp)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) selectedContainerColor else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp),
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ValidationErrorBanner(message: String) {
    val errorTint = MaterialTheme.colorScheme.error
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, errorTint.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = errorTint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = errorTint,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun authOutlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
)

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
