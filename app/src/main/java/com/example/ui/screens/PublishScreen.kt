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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.VideoCameraBack
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import com.example.data.AngolaGeography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.EmotionalCategory
import com.example.data.FeedType
import com.example.data.LocalMediaStorage
import com.example.data.ProductCategories
import com.example.data.ProductMediaType
import com.example.data.ProductPostMode
import com.example.data.ProductRepository
import com.example.data.SellerProfileEntity
import com.example.i18n.AppI18n
import com.example.i18n.tr
import com.example.i18n.trCategory
import com.example.i18n.trFormat
import com.example.ui.PublishFormState
import com.example.ui.components.SellerRegistrationGate
import com.example.ui.theme.iosTabular
import com.example.util.ChatAttachmentCodec
import com.example.util.ChatFileHelper
import com.example.util.FilebinUploadHelper
import com.example.util.FormatUtils
import com.example.util.InputSanitizer
import com.example.util.PublishFileAttachment
import java.io.File

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PublishScreen(
    form: PublishFormState,
    onTitleChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onPriceChanged: (String) -> Unit,
    onIsNegotiableChanged: (Boolean) -> Unit,
    onAlternativeContactChanged: (String) -> Unit = {},
    onCategoryChanged: (String) -> Unit,
    onIsFeaturedChanged: (Boolean) -> Unit,
    onSponsorDaysChanged: (Int) -> Unit,
    onUseDefaultSponsorLocationChanged: (Boolean) -> Unit = {},
    onSponsorTargetProvinceChanged: (String) -> Unit = {},
    onSponsorTargetMunicipalityChanged: (String) -> Unit = {},
    onMediaTypeChanged: (ProductMediaType) -> Unit,
    onPhotosPicked: (List<Uri>) -> Int,
    onVideoPicked: (Uri?) -> Unit,
    onAddCapturedPhoto: (Uri) -> Unit,
    onSetCapturedVideo: (Uri) -> Unit,
    onCreateTempCameraImageUri: () -> Pair<File, Uri>,
    onCreateTempCameraVideoUri: () -> Pair<File, Uri>,
    onRemoveMediaAt: (Int) -> Unit,
    onAddFilebinAttachment: (PublishFileAttachment) -> Unit = {},
    onRemoveFilebinAttachment: (PublishFileAttachment) -> Unit = {},
    onPublishDestinationChanged: (String) -> Unit = {},
    onMarketPostModeChanged: (String) -> Unit = {},
    onSocialCategoryChanged: (String) -> Unit = {},
    onPublishSocialClick: () -> Unit = {},
    onPublishClick: () -> Unit,
    sellerProfile: SellerProfileEntity? = null,
    todayPublishCount: Int = 0,
    onOpenSellerPlan: () -> Unit = {},
    onOpenWalletTopUp: () -> Unit = {},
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onVerifySellerRecovery: (suspend (String, String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onSetSellerPin: ((String, String, (Result<SellerProfileEntity>) -> Unit) -> Unit)? = null,
    onLoginSeller: ((SellerProfileEntity) -> Unit)? = null,
    onCompleteAccountRecovery: (suspend (String, String, String, String) -> Result<SellerProfileEntity>)? = null,
    onCheckRecoveryCode: (suspend (String, String) -> Result<com.example.data.SellerRecoverySqlOutcome>)? = null,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    if (sellerProfile == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(tr("Publicar na Konexão")) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("publish_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = tr("Voltar"),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
            modifier = modifier,
        ) { innerPadding ->
            SellerRegistrationGate(
                onCreateTempCameraImageUri = onCreateTempCameraImageUri,
                onRegisterSeller = onRegisterSeller,
                onVerifySellerRecovery = onVerifySellerRecovery,
                onSetSellerPin = onSetSellerPin,
                onLoginSeller = onLoginSeller,
                onCompleteAccountRecovery = onCompleteAccountRecovery,
                onCheckRecoveryCode = onCheckRecoveryCode,
                isPublishGate = true,
                onDismiss = onBack,
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    val context = LocalContext.current
    val isPersonAccount = sellerProfile.isPersonAccount()
    val isVerifiedSeller = sellerProfile.isVerifiedSeller()
    val dailyLimit = sellerProfile.dailyPublishLimit()
    val walletBalance = sellerProfile.walletBalanceKz
    val minSponsorCost = ProductRepository.SPONSOR_PRICE_1D_DT
    val selectedSponsorCost = ProductRepository.sponsorCostForDays(form.sponsorDays)
    val totalFilesCount = form.selectedUris.size + form.filebinAttachments.size
    val remainingFileSlots = (LocalMediaStorage.MAX_PUBLICATION_FILES - totalFilesCount).coerceAtLeast(0)

    LaunchedEffect(isPersonAccount, form.publishDestination) {
        if (isPersonAccount && form.publishDestination != FeedType.COMUNIDADE) {
            onPublishDestinationChanged(FeedType.COMUNIDADE)
        } else if (!isPersonAccount && form.publishDestination == FeedType.MUNDO) {
            onPublishDestinationChanged(FeedType.COMUNIDADE)
        }
    }

    var pendingCameraAction by remember { mutableStateOf<String?>(null) }
    var currentCameraTempPair by remember { mutableStateOf<Pair<File, Uri>?>(null) }
    var showCameraPermissionRationale by remember { mutableStateOf(false) }
    var showInsufficientSponsorBalanceDialog by remember { mutableStateOf(false) }

    // Launcher for Photo Capture
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val temp = currentCameraTempPair
        if (success && temp != null) {
            onAddCapturedPhoto(temp.second)
            Toast.makeText(context, AppI18n.get("Foto adicionada à publicação!"), Toast.LENGTH_SHORT).show()
        }
    }

    // Launcher for Video Capture
    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo(),
    ) { success ->
        val temp = currentCameraTempPair
        if (success && temp != null) {
            onSetCapturedVideo(temp.second)
            Toast.makeText(
                context,
                AppI18n.get("Vídeo gravado! Se ultrapassar 30s, será cortado automaticamente."),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    // Camera Permission Launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            when (pendingCameraAction) {
                "PHOTO" -> {
                    val pair = onCreateTempCameraImageUri()
                    currentCameraTempPair = pair
                    takePictureLauncher.launch(pair.second)
                }
                "VIDEO" -> {
                    val pair = onCreateTempCameraVideoUri()
                    currentCameraTempPair = pair
                    captureVideoLauncher.launch(pair.second)
                }
            }
            pendingCameraAction = null
        } else {
            showCameraPermissionRationale = true
            pendingCameraAction = null
        }
    }

    fun launchCameraForPhoto() {
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            val pair = onCreateTempCameraImageUri()
            currentCameraTempPair = pair
            takePictureLauncher.launch(pair.second)
        } else {
            pendingCameraAction = "PHOTO"
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun launchCameraForVideo() {
        val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
        if (permissionCheck == PackageManager.PERMISSION_GRANTED) {
            val pair = onCreateTempCameraVideoUri()
            currentCameraTempPair = pair
            captureVideoLauncher.launch(pair.second)
        } else {
            pendingCameraAction = "VIDEO"
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // System Gallery Pickers (zero-permission on modern Android)
    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = LocalMediaStorage.MAX_PUBLICATION_FILES),
    ) { uris ->
        if (uris.isNotEmpty()) {
            val dropped = onPhotosPicked(uris)
            if (dropped > 0) {
                Toast.makeText(
                    context,
                    AppI18n.format("Limite total de 4 ficheiros atingido. %d ficheiro(s) extra ignorado(s).", dropped),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    val singlePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPhotosPicked(listOf(uri))
        }
    }

    val videoGalleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        onVideoPicked(uri)
    }

    // Anexos multimédia / documentos via Filebin.net (Vídeo, Áudio e Documentos)
    var isUploadingFilebin by remember { mutableStateOf(false) }
    var filebinUploadProgress by remember { mutableStateOf(0f) }
    var filebinUploadLabel by remember { mutableStateOf("") }
    var pendingFilebinKind by remember { mutableStateOf("DOCUMENT") }

    val filebinPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        if (form.selectedUris.size + form.filebinAttachments.size >= LocalMediaStorage.MAX_PUBLICATION_FILES) {
            Toast.makeText(
                context,
                AppI18n.get("Limite máximo de 4 ficheiros por publicação atingido."),
                Toast.LENGTH_SHORT,
            ).show()
            return@rememberLauncherForActivityResult
        }
        val (displayName, mimeType) = ChatFileHelper.resolvePickedFileDetails(context, uri)
        if (FilebinUploadHelper.isDangerousFile(displayName, mimeType)) {
            Toast.makeText(
                context,
                AppI18n.get("Por segurança, ficheiros .exe, .apk e .bat são bloqueados."),
                Toast.LENGTH_LONG,
            ).show()
            return@rememberLauncherForActivityResult
        }

        val picked = ChatFileHelper.copyUriToTempFile(context, uri, displayName, mimeType)
        if (picked == null) {
            Toast.makeText(context, AppI18n.get("Não foi possível ler o ficheiro selecionado."), Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        if (FilebinUploadHelper.containsDangerousZipContent(picked.file, picked.displayName)) {
            runCatching { picked.file.delete() }
            Toast.makeText(
                context,
                AppI18n.get("O arquivo .zip contém ficheiros executáveis bloqueados (.exe, .apk, .bat)."),
                Toast.LENGTH_LONG,
            ).show()
            return@rememberLauncherForActivityResult
        }

        val kind = pendingFilebinKind
        val fileSize = picked.file.length()
        isUploadingFilebin = true
        filebinUploadProgress = 0f
        filebinUploadLabel = AppI18n.get("A carregar para o servidor Konexão...")

        val localCoverFile = if (kind == "VIDEO") {
            ChatFileHelper.extractVideoThumbnailToMediaDir(context, picked.file)
        } else {
            null
        }

        FilebinUploadHelper.uploadToFilebin(
            file = picked.file,
            mimeType = picked.mimeType,
            authorName = sellerProfile?.name.orEmpty(),
            onProgress = { progress -> filebinUploadProgress = progress * if (localCoverFile != null) 0.9f else 1f },
            onSuccess = { finalUrl ->
                runCatching { picked.file.delete() }
                if (localCoverFile != null && localCoverFile.exists()) {
                    FilebinUploadHelper.uploadToFilebin(
                        file = localCoverFile,
                        mimeType = "image/jpeg",
                        authorName = sellerProfile?.name.orEmpty(),
                        onProgress = { coverProg ->
                            filebinUploadProgress = 0.9f + (coverProg * 0.1f)
                        },
                        onSuccess = { coverUrl ->
                            isUploadingFilebin = false
                            filebinUploadProgress = 0f
                            filebinUploadLabel = ""
                            onAddFilebinAttachment(
                                PublishFileAttachment(
                                    kind = kind,
                                    fileName = picked.displayName,
                                    mimeType = picked.mimeType,
                                    sizeBytes = fileSize,
                                    url = finalUrl,
                                    thumbnailUrl = coverUrl,
                                ),
                            )
                            Toast.makeText(context, AppI18n.format("%s carregado com sucesso!", picked.displayName), Toast.LENGTH_SHORT).show()
                        },
                        onError = {
                            isUploadingFilebin = false
                            filebinUploadProgress = 0f
                            filebinUploadLabel = ""
                            onAddFilebinAttachment(
                                PublishFileAttachment(
                                    kind = kind,
                                    fileName = picked.displayName,
                                    mimeType = picked.mimeType,
                                    sizeBytes = fileSize,
                                    url = finalUrl,
                                    thumbnailUrl = localCoverFile.name,
                                ),
                            )
                            Toast.makeText(context, AppI18n.format("%s carregado com sucesso!", picked.displayName), Toast.LENGTH_SHORT).show()
                        },
                    )
                } else {
                    isUploadingFilebin = false
                    filebinUploadProgress = 0f
                    filebinUploadLabel = ""
                    onAddFilebinAttachment(
                        PublishFileAttachment(
                            kind = kind,
                            fileName = picked.displayName,
                            mimeType = picked.mimeType,
                            sizeBytes = fileSize,
                            url = finalUrl,
                        ),
                    )
                    Toast.makeText(context, AppI18n.format("%s carregado com sucesso!", picked.displayName), Toast.LENGTH_SHORT).show()
                }
            },
            onError = { errMsg ->
                runCatching { picked.file.delete() }
                runCatching { localCoverFile?.delete() }
                isUploadingFilebin = false
                filebinUploadProgress = 0f
                filebinUploadLabel = ""
                Toast.makeText(context, AppI18n.translateDynamic(errMsg), Toast.LENGTH_LONG).show()
            },
        )
    }

    fun launchFilebinPicker(kind: String, mimeTypes: Array<String>) {
        if (isUploadingFilebin || form.isPublishing) return
        if (remainingFileSlots <= 0) {
            Toast.makeText(
                context,
                AppI18n.get("Limite máximo de 4 ficheiros por publicação atingido."),
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        pendingFilebinKind = kind
        filebinPickerLauncher.launch(mimeTypes)
    }

    fun removeFilebinAttachment(item: PublishFileAttachment) {
        onRemoveFilebinAttachment(item)
    }

    fun handleToggleSponsor(wantEnabled: Boolean) {
        if (!wantEnabled) {
            onIsFeaturedChanged(false)
            return
        }
        if (walletBalance < minSponsorCost) {
            showInsufficientSponsorBalanceDialog = true
            onIsFeaturedChanged(false)
        } else {
            onIsFeaturedChanged(true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isPersonAccount) tr("Publicar na Konexão") else tr("Publicar Anúncio"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("publish_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = tr("Voltar"),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Destination Selector (STORE only: Produto/Serviço vs Publicação/Novidade; PERSON uses simplified social flow)
            if (!isPersonAccount) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = form.publishDestination == "MERCADO",
                        onClick = { onPublishDestinationChanged("MERCADO") },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = { Icon(Icons.Outlined.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("publish_dest_mercado"),
                    ) {
                        Text(tr("Produto / Serviço"), maxLines = 1)
                    }
                    SegmentedButton(
                        selected = form.publishDestination != "MERCADO",
                        onClick = { onPublishDestinationChanged(FeedType.COMUNIDADE) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = { Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("publish_dest_comunidade"),
                    ) {
                        Text(tr("Publicação / Novidade"), maxLines = 1)
                    }
                }
            }

            if (isPersonAccount || form.publishDestination != "MERCADO") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = if (isPersonAccount) tr("Partilhar com a tua rede") else tr("Nova Publicação Comercial"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )

                        if (!isPersonAccount) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = tr("Estilo da publicação (opcional)"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        EmotionalCategory.HUMOR to tr("😂 Humor"),
                                        EmotionalCategory.DEBATE to tr("💬 Debate"),
                                        EmotionalCategory.ALERTA to tr("📢 Alerta"),
                                    ).forEach { (catKey, catLabel) ->
                                        FilterChip(
                                            selected = form.socialCategory == catKey,
                                            onClick = { onSocialCategoryChanged(catKey) },
                                            label = { Text(catLabel) },
                                            modifier = Modifier.testTag("publish_social_cat_$catKey"),
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = form.description,
                            onValueChange = onDescriptionChanged,
                            label = {
                                Text(
                                    when {
                                        form.filebinAttachments.isNotEmpty() -> tr("Texto livre (opcional com anexo)")
                                        isPersonAccount -> tr("O que queres partilhar? *")
                                        else -> tr("Escreve a tua publicação livremente *")
                                    },
                                )
                            },
                            placeholder = {
                                Text(
                                    if (isPersonAccount) {
                                        tr("Escreve um pensamento, novidade ou momento do teu dia...")
                                    } else {
                                        tr("Partilha novidades da loja, opiniões ou informações livremente...")
                                    },
                                )
                            },
                            minLines = 5,
                            maxLines = 10,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_social_description_input"),
                        )

                        // Fotos opcionais (até 4 fotos — organizadas em mosaico no feed)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tr("Mídia e Ficheiros (máx. 4)"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                                Text(
                                    text = trFormat("%d / 4 ficheiros", totalFilesCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (remainingFileSlots == 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                            if (form.selectedUris.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                ) {
                                    itemsIndexed(form.selectedUris) { index, uri ->
                                        Box(
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(MaterialTheme.shapes.medium)
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(uri)
                                                    .crossfade(true)
                                                    .build(),
                                                contentDescription = trFormat("Foto %d", index + 1),
                                                contentScale = ContentScale.Crop,
                                                alignment = Alignment.TopCenter,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            IconButton(
                                                onClick = { onRemoveMediaAt(index) },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(28.dp)
                                                    .padding(4.dp)
                                                    .background(
                                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                                        shape = CircleShape,
                                                    ),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = trFormat("Remover foto %d", index + 1),
                                                    tint = MaterialTheme.colorScheme.surface,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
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
                                        if (remainingFileSlots <= 0) {
                                            Toast.makeText(context, AppI18n.get("Limite máximo de 4 ficheiros atingido."), Toast.LENGTH_SHORT).show()
                                        } else {
                                            launchCameraForPhoto()
                                        }
                                    },
                                    enabled = !form.isPublishing && remainingFileSlots > 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Tirar Foto"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (remainingFileSlots <= 0) {
                                            Toast.makeText(context, AppI18n.get("Limite máximo de 4 ficheiros atingido."), Toast.LENGTH_SHORT).show()
                                        } else if (remainingFileSlots == 1) {
                                            singlePhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        } else {
                                            multiPhotoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                            )
                                        }
                                    },
                                    enabled = !form.isPublishing && remainingFileSlots > 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Da Galeria"))
                                }
                            }
                        }

                        PublishFilebinAttachmentsSection(
                            attachments = form.filebinAttachments,
                            remainingSlots = remainingFileSlots,
                            isUploading = isUploadingFilebin,
                            uploadProgress = filebinUploadProgress,
                            uploadingLabel = filebinUploadLabel,
                            enabled = !form.isPublishing && !isUploadingFilebin,
                            onAttachVideo = { launchFilebinPicker("VIDEO", arrayOf("video/*")) },
                            onAttachAudio = { launchFilebinPicker("AUDIO", arrayOf("audio/*")) },
                            onAttachDocument = {
                                launchFilebinPicker(
                                    "DOCUMENT",
                                    arrayOf(
                                        "application/pdf",
                                        "application/msword",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "text/plain",
                                        "*/*",
                                    ),
                                )
                            },
                            onRemoveAttachment = ::removeFilebinAttachment,
                        )

                        if (form.errorMessage != null) {
                            Text(
                                text = tr(form.errorMessage),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }

                        Button(
                            onClick = {
                                onTitleChanged("")
                                if (isPersonAccount) {
                                    onPublishDestinationChanged(FeedType.COMUNIDADE)
                                }
                                onPublishSocialClick()
                            },
                            enabled = !form.isPublishing && !isUploadingFilebin,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("publish_social_submit_button"),
                        ) {
                            if (form.isPublishing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(tr("A publicar..."))
                            } else {
                                Text(tr("Publicar na Konexão"))
                            }
                        }
                    }
                }
            } else {
                // MERCADO MODE TOGGLE: Publicar Anúncio vs O que Procuras
                val isWantedMode = form.marketPostMode == ProductPostMode.WANTED
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !isWantedMode,
                    onClick = { onMarketPostModeChanged(ProductPostMode.SELL) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("publish_mode_sell"),
                ) {
                    Text(tr("Publicar Anúncio"))
                }
                SegmentedButton(
                    selected = isWantedMode,
                    onClick = { onMarketPostModeChanged(ProductPostMode.WANTED) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("publish_mode_wanted"),
                ) {
                    Text(tr("O que Procuras"))
                }
            }

            // PRODUCT BASIC INFO: TITLE, DESCRIPTION & CATEGORY
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.large,
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    OutlinedTextField(
                        value = form.title,
                        onValueChange = { onTitleChanged(it.take(InputSanitizer.MAX_PRODUCT_TITLE)) },
                        label = {
                            Text(if (isWantedMode) tr("O que está à procura? *") else tr("Tema / Nome do produto *"))
                        },
                        placeholder = {
                            Text(
                                if (isWantedMode) {
                                    tr("Ex: Procuro iPhone 13 usado")
                                } else {
                                    tr("Ex: Ténis Nike, Gerador 5kVA")
                                },
                            )
                        },
                        supportingText = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(tr("Máximo 30 caracteres"))
                                Text("${form.title.length}/${InputSanitizer.MAX_PRODUCT_TITLE}")
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_title_input"),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = form.description,
                            onValueChange = onDescriptionChanged,
                            label = {
                                Text(
                                    when {
                                        form.filebinAttachments.isNotEmpty() -> if (isWantedMode) {
                                            tr("Detalhes livres (opcional com anexo)")
                                        } else {
                                            tr("Descrição livre (opcional com anexo)")
                                        }
                                        isWantedMode -> tr("Detalhes do que procura *")
                                        else -> tr("Descrição livre do produto *")
                                    },
                                )
                            },
                            placeholder = {
                                Text(
                                    if (isWantedMode) {
                                        tr("Ex: Cor preferida, estado aceitável, zona de entrega ou urgência...")
                                    } else {
                                        tr("Ex: Estado de conservação, especificações técnicas, cor, tamanho, entrega...")
                                    },
                                )
                            },
                            minLines = 4,
                            maxLines = 8,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_description_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = tr("Descreva bem para facilitar a pesquisa e negociação."),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = trFormat("%d caracteres", form.description.length),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr("Categoria"),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            ProductCategories.all.forEach { category ->
                                FilterChip(
                                    selected = form.category == category,
                                    onClick = { onCategoryChanged(category) },
                                    label = { Text(trCategory(category)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                    modifier = Modifier.testTag("publish_category_$category"),
                                )
                            }
                        }
                    }
                }
            }

            // PRICE & NEGOTIATION
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.large,
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isWantedMode) tr("Orçamento & Contacto") else tr("Preço & Negociação"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    OutlinedTextField(
                        value = form.priceInput,
                        onValueChange = onPriceChanged,
                        label = {
                            Text(if (isWantedMode) tr("Orçamento em Kwanzas (opcional)") else tr("Preço em Kwanzas (Kz) *"))
                        },
                        placeholder = { Text(tr("Ex: 35000")) },
                        suffix = { Text("Kz") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("publish_price_input"),
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onIsNegotiableChanged(!form.isNegotiable) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Preço negociável (aberto a contrapropostas)"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = tr("Mostra a etiqueta 'Negociável' na vitrine para atrair mais compradores"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = form.isNegotiable,
                            onCheckedChange = onIsNegotiableChanged,
                            modifier = Modifier.testTag("publish_negotiable_switch"),
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = trFormat("WhatsApp principal (registado): %s", sellerProfile.contact.ifBlank { tr("Não definido") }),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        OutlinedTextField(
                            value = form.alternativeContact,
                            onValueChange = onAlternativeContactChanged,
                            label = { Text(tr("Contacto alternativo para chamadas (opcional)")) },
                            placeholder = { Text(tr("Ex: 923 000 000 (número sem WhatsApp)")) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Phone,
                                    contentDescription = null,
                                )
                            },
                            supportingText = {
                                Text(tr("Ao tocar em 'Ligar', os compradores ligam para este número. O WhatsApp usa sempre o contacto registado."))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("publish_alternative_contact_input"),
                        )
                    }
                }
            }

            // MEDIA UPLOAD: PHOTOS (max 4) OR VIDEO (max 30s auto-trim, verified accounts only)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.large,
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isWantedMode) tr("Fotos de Referência (opcional)") else tr("Mídia do Produto *"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (totalFilesCount > 0) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ) {
                            Text(
                                text = trFormat("%d / 4 ficheiros", totalFilesCount),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (totalFilesCount > 0) {
                                    MaterialTheme.colorScheme.onTertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = form.mediaType == ProductMediaType.PHOTOS,
                            onClick = { onMediaTypeChanged(ProductMediaType.PHOTOS) },
                            label = { Text(tr("Fotos")) },
                            leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = form.mediaType == ProductMediaType.VIDEO,
                            onClick = { onMediaTypeChanged(ProductMediaType.VIDEO) },
                            label = { Text(tr("Vídeo")) },
                            leadingIcon = { Icon(Icons.Outlined.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = form.mediaType == ProductMediaType.AUDIO || form.mediaType == ProductMediaType.MUSIC,
                            onClick = { onMediaTypeChanged(ProductMediaType.AUDIO) },
                            label = { Text(tr("Áudio/Música")) },
                            leadingIcon = { Icon(Icons.Outlined.Videocam, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f),
                        )
                        FilterChip(
                            selected = form.mediaType == ProductMediaType.DOCUMENT || form.mediaType == ProductMediaType.FILE,
                            onClick = { onMediaTypeChanged(ProductMediaType.DOCUMENT) },
                            label = { Text(tr("Documento")) },
                            leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    if (form.mediaType == ProductMediaType.PHOTOS) {
                        if (form.selectedUris.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                itemsIndexed(form.selectedUris) { index, uri ->
                                    Box(
                                        modifier = Modifier
                                            .size(104.dp)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(uri)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = trFormat("Foto %d", index + 1),
                                            contentScale = ContentScale.Crop,
                                            alignment = Alignment.TopCenter,
                                            modifier = Modifier.fillMaxSize(),
                                        )

                                        Surface(
                                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.78f),
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(6.dp),
                                        ) {
                                            Text(
                                                text = "${index + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }

                                        IconButton(
                                            onClick = { onRemoveMediaAt(index) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(32.dp)
                                                .padding(4.dp)
                                                .background(
                                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                                                    shape = CircleShape,
                                                )
                                                .testTag("remove_photo_$index"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = trFormat("Remover foto %d", index + 1),
                                                tint = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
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
                                    if (remainingFileSlots <= 0) {
                                        Toast.makeText(context, AppI18n.get("Limite máximo de 4 ficheiros atingido."), Toast.LENGTH_SHORT).show()
                                    } else {
                                        launchCameraForPhoto()
                                    }
                                },
                                enabled = !form.isPublishing && remainingFileSlots > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("camera_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CameraAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Tirar Foto"))
                            }

                            OutlinedButton(
                                onClick = {
                                    if (remainingFileSlots <= 0) {
                                        Toast.makeText(context, AppI18n.get("Limite máximo de 4 ficheiros atingido."), Toast.LENGTH_SHORT).show()
                                    } else if (remainingFileSlots == 1) {
                                        singlePhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    } else {
                                        multiPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    }
                                },
                                enabled = !form.isPublishing && remainingFileSlots > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("gallery_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Da Galeria"))
                            }
                        }
                    } else if (
                        form.mediaType == ProductMediaType.AUDIO ||
                        form.mediaType == ProductMediaType.MUSIC
                    ) {
                        Text(
                            text = tr("Anexe um ficheiro de áudio ou música para partilhar na sua publicação."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = { launchFilebinPicker("AUDIO", arrayOf("audio/*")) },
                            enabled = !form.isPublishing && !isUploadingFilebin && remainingFileSlots > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("publish_audio_filebin_button"),
                        ) {
                            Icon(Icons.Outlined.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Selecionar Áudio / Música"))
                        }
                    } else if (
                        form.mediaType == ProductMediaType.DOCUMENT ||
                        form.mediaType == ProductMediaType.FILE
                    ) {
                        Text(
                            text = tr("Anexe um documento PDF, Word, ZIP ou catálogo seguro."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(
                            onClick = {
                                launchFilebinPicker(
                                    "DOCUMENT",
                                    arrayOf(
                                        "application/pdf",
                                        "application/msword",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "application/zip",
                                        "text/plain",
                                        "*/*",
                                    ),
                                )
                            },
                            enabled = !form.isPublishing && !isUploadingFilebin && remainingFileSlots > 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("publish_document_filebin_button"),
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Selecionar Documento"))
                        }
                    } else if (!isVerifiedSeller) {
                        // Video exclusive for verified accounts
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = tr("Vídeos são exclusivos para contas verificadas ✓"),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                Text(
                                    text = tr("Verifique a sua conta com o Bilhete de Identidade para publicar vídeos de até 30 segundos (com corte automático)."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                                )
                                Button(
                                    onClick = onOpenSellerPlan,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("publish_verify_for_video_button"),
                                ) {
                                    Text(tr("Verificar Conta"))
                                }
                            }
                        }
                    } else {
                        // Verified account Video Mode (max 30s auto-trim)
                        Text(
                            text = tr("Duração máxima: 30 segundos. Vídeos mais longos são cortados automaticamente pela plataforma."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        if (form.selectedUris.isNotEmpty()) {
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                        Column {
                                            Text(
                                                text = tr("1 vídeo selecionado"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                            Text(
                                                text = tr("Será limitado a 30s ao publicar"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveMediaAt(0) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("remove_video_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = tr("Remover vídeo"),
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { launchCameraForVideo() },
                                enabled = !form.isPublishing && (remainingFileSlots > 0 || form.selectedUris.isNotEmpty()),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("camera_video_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VideoCameraBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Gravar Vídeo"))
                            }

                            OutlinedButton(
                                onClick = {
                                    videoGalleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                    )
                                },
                                enabled = !form.isPublishing && (remainingFileSlots > 0 || form.selectedUris.isNotEmpty()),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("gallery_video_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Da Galeria"))
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

                    PublishFilebinAttachmentsSection(
                        attachments = form.filebinAttachments,
                        remainingSlots = remainingFileSlots,
                        isUploading = isUploadingFilebin,
                        uploadProgress = filebinUploadProgress,
                        uploadingLabel = filebinUploadLabel,
                        enabled = !form.isPublishing && !isUploadingFilebin,
                        onAttachVideo = { launchFilebinPicker("VIDEO", arrayOf("video/*")) },
                        onAttachAudio = { launchFilebinPicker("AUDIO", arrayOf("audio/*")) },
                        onAttachDocument = {
                            launchFilebinPicker(
                                "DOCUMENT",
                                arrayOf(
                                    "application/pdf",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                    "text/plain",
                                    "*/*",
                                ),
                            )
                        },
                        onRemoveAttachment = ::removeFilebinAttachment,
                    )
                }
            }

            // PATROCINAR ESTE PRODUTO (Desconto automático na carteira + escolha de dias)
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (form.isFeatured) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = if (form.isFeatured) 1.5.dp else 1.dp,
                        color = if (form.isFeatured) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        shape = MaterialTheme.shapes.large,
                    ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { handleToggleSponsor(!form.isFeatured) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tr("Patrocinar este produto"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = trFormat("Destaque no topo da vitrine com selo '🔥 Patrocinado' (desde %s/dia)", FormatUtils.formatDt(minSponsorCost)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = form.isFeatured,
                            onCheckedChange = { handleToggleSponsor(it) },
                            modifier = Modifier.testTag("publish_featured_switch"),
                        )
                    }

                    AnimatedVisibility(visible = form.isFeatured) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = tr("Por quantos dias quer patrocinar?"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )

                            val dayOptions = listOf(1, 3, 7)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                dayOptions.forEach { days ->
                                    val cost = ProductRepository.sponsorCostForDays(days)
                                    val selected = form.sponsorDays == days
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSponsorDaysChanged(days) },
                                        label = {
                                            Text(
                                                text = if (days > 1) {
                                                    trFormat("%d dias • %s", days, FormatUtils.formatDt(cost))
                                                } else {
                                                    trFormat("%d dia • %s", days, FormatUtils.formatDt(cost))
                                                },
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                        ),
                                        modifier = Modifier.testTag("sponsor_days_$days"),
                                    )
                                }
                            }

                            // Localização prioritária do patrocínio
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tr("Localização prioritária do patrocínio:"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val defaultLocName = sellerProfile?.originProvince?.ifBlank { form.originProvince } ?: form.originProvince
                                    FilterChip(
                                        selected = form.useDefaultSponsorLocation,
                                        onClick = { onUseDefaultSponsorLocationChanged(true) },
                                        label = {
                                            Text(
                                                text = trFormat("Padrão (%s)", defaultLocName),
                                                fontWeight = if (form.useDefaultSponsorLocation) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier.weight(1f).testTag("sponsor_location_default"),
                                    )
                                    FilterChip(
                                        selected = !form.useDefaultSponsorLocation,
                                        onClick = { onUseDefaultSponsorLocationChanged(false) },
                                        label = {
                                            Text(
                                                text = tr("Outra Província"),
                                                fontWeight = if (!form.useDefaultSponsorLocation) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        ),
                                        modifier = Modifier.weight(1f).testTag("sponsor_location_custom"),
                                    )
                                }

                                if (!form.useDefaultSponsorLocation) {
                                    var provExpanded by remember { mutableStateOf(false) }
                                    var munExpanded by remember { mutableStateOf(false) }
                                    val sponsorMunicipalities = remember(form.sponsorTargetProvince) {
                                        AngolaGeography.getMunicipalities(form.sponsorTargetProvince)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ExposedDropdownMenuBox(
                                            expanded = provExpanded,
                                            onExpandedChange = { provExpanded = it },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            OutlinedTextField(
                                                value = form.sponsorTargetProvince,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text(tr("Província")) },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provExpanded) },
                                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth(),
                                            )
                                            ExposedDropdownMenu(
                                                expanded = provExpanded,
                                                onDismissRequest = { provExpanded = false },
                                            ) {
                                                AngolaGeography.provinces.forEach { prov ->
                                                    DropdownMenuItem(
                                                        text = { Text(prov) },
                                                        onClick = {
                                                            onSponsorTargetProvinceChanged(prov)
                                                            provExpanded = false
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
                                                value = form.sponsorTargetMunicipality,
                                                onValueChange = {},
                                                readOnly = true,
                                                label = { Text(tr("Município")) },
                                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = munExpanded) },
                                                modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable, true).fillMaxWidth(),
                                            )
                                            ExposedDropdownMenu(
                                                expanded = munExpanded,
                                                onDismissRequest = { munExpanded = false },
                                            ) {
                                                sponsorMunicipalities.forEach { mun ->
                                                    DropdownMenuItem(
                                                        text = { Text(mun) },
                                                        onClick = {
                                                            onSponsorTargetMunicipalityChanged(mun)
                                                            munExpanded = false
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            val hasEnoughForSelected = walletBalance >= selectedSponsorCost
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (hasEnoughForSelected) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.errorContainer
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = tr("Saldo na carteira:"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = FormatUtils.formatDt(walletBalance),
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold).iosTabular(),
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = trFormat("Desconto automático (%dd):", form.sponsorDays),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "-${FormatUtils.formatDt(selectedSponsorCost)}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold).iosTabular(),
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    if (hasEnoughForSelected) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = tr("Saldo após publicar:"),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = FormatUtils.formatDt(walletBalance - selectedSponsorCost),
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold).iosTabular(),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = when {
                                                isPersonAccount -> trFormat("Saldo insuficiente para %d dias. Receba DT no seu Nº de Conta ou ganhe +100 DT convidando amigos.", form.sponsorDays)
                                                !isVerifiedSeller -> trFormat("Saldo insuficiente para %d dias. Verifique o BI da sua loja para receber +300 DT e carregar.", form.sponsorDays)
                                                else -> trFormat("Saldo insuficiente para %d dias. Escolha menos dias ou carregue a carteira.", form.sponsorDays)
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                        TextButton(
                                            onClick = {
                                                if (!isPersonAccount && !isVerifiedSeller) {
                                                    onOpenSellerPlan()
                                                } else {
                                                    onOpenWalletTopUp()
                                                }
                                            },
                                            modifier = Modifier.align(Alignment.End),
                                        ) {
                                            Text(
                                                when {
                                                    isPersonAccount -> tr("Abrir Carteira")
                                                    !isVerifiedSeller -> tr("Verificar BI (+300 DT)")
                                                    else -> tr("Carregar a Carteira")
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (form.errorMessage != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tr(form.errorMessage),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            // Submit Button
            val sponsorBalanceOk = !form.isFeatured || walletBalance >= selectedSponsorCost
            Button(
                onClick = onPublishClick,
                enabled = !form.isPublishing && !isUploadingFilebin && sponsorBalanceOk,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_submit_button"),
            ) {
                if (form.isPublishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(tr("A publicar..."))
                } else if (!sponsorBalanceOk) {
                    Text(
                        text = tr("Saldo insuficiente para patrocínio"),
                        style = MaterialTheme.typography.labelLarge,
                    )
                } else {
                    Text(
                        text = when {
                            form.isFeatured -> trFormat("Publicar e Patrocinar (-%s)", FormatUtils.formatDt(selectedSponsorCost))
                            isWantedMode -> tr("Publicar em O que Procuras")
                            else -> tr("Publicar na Konexão")
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            }

            Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showInsufficientSponsorBalanceDialog) {
        AlertDialog(
            onDismissRequest = { showInsufficientSponsorBalanceDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(tr("Saldo Insuficiente na Carteira")) },
            text = {
                Text(
                    when {
                        isPersonAccount ->
                            trFormat("Saldo atual: %s (mínimo de %s). Contas Pessoa podem receber DT no Nº de Conta ou ganhar +100 DT convidando amigos.", FormatUtils.formatDt(walletBalance), FormatUtils.formatDt(minSponsorCost))
                        !isVerifiedSeller ->
                            trFormat("Saldo atual: %s (mínimo de %s). Verifique o BI da sua loja para receber +300 DT de bónus e desbloquear carregamentos.", FormatUtils.formatDt(walletBalance), FormatUtils.formatDt(minSponsorCost))
                        else ->
                            trFormat("Não tem saldo suficiente para patrocinar este produto (mínimo de %s para 1 dia; saldo atual: %s).", FormatUtils.formatDt(minSponsorCost), FormatUtils.formatDt(walletBalance))
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInsufficientSponsorBalanceDialog = false
                        if (!isPersonAccount && !isVerifiedSeller) {
                            onOpenSellerPlan()
                        } else {
                            onOpenWalletTopUp()
                        }
                    },
                    modifier = Modifier.testTag("sponsor_dialog_topup_button"),
                ) {
                    Text(
                        when {
                            isPersonAccount -> tr("Abrir Carteira")
                            !isVerifiedSeller -> tr("Verificar BI")
                            else -> tr("Carregar")
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showInsufficientSponsorBalanceDialog = false }) {
                    Text(tr("Agora Não"))
                }
            },
        )
    }

    if (showCameraPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showCameraPermissionRationale = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            title = { Text(tr("Permissão de Câmara Necessária")) },
            text = {
                Text(
                    tr("A Konexão precisa da permissão de câmara para fotografar ou gravar produtos diretamente para o seu catálogo."),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCameraPermissionRationale = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                ) {
                    Text(tr("Conceder Permissão"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraPermissionRationale = false }) {
                    Text(tr("Agora Não"))
                }
            },
        )
    }
}

@Composable
private fun PublishFilebinAttachmentsSection(
    attachments: List<PublishFileAttachment>,
    remainingSlots: Int,
    isUploading: Boolean,
    uploadProgress: Float,
    uploadingLabel: String,
    enabled: Boolean,
    onAttachVideo: () -> Unit,
    onAttachAudio: () -> Unit,
    onAttachDocument: () -> Unit,
    onRemoveAttachment: (PublishFileAttachment) -> Unit,
) {
    val context = LocalContext.current
    var downloadingUrl by remember { mutableStateOf<String?>(null) }
    val canAddMore = enabled && remainingSlots > 0

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (remainingSlots > 0) {
                if (remainingSlots == 1) {
                    trFormat("Anexar Vídeo, Áudio ou Documentos (%d vaga restante)", remainingSlots)
                } else {
                    trFormat("Anexar Vídeo, Áudio ou Documentos (%d vagas restantes)", remainingSlots)
                }
            } else {
                tr("Limite de 4 ficheiros atingido (remova um para anexar outro)")
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (remainingSlots > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onAttachVideo,
                enabled = canAddMore,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("publish_attach_video_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("Vídeo"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onAttachAudio,
                enabled = canAddMore,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("publish_attach_audio_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AudioFile,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("Áudio"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            OutlinedButton(
                onClick = onAttachDocument,
                enabled = canAddMore,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("publish_attach_document_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(tr("Docs"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (isUploading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("publish_filebin_upload_progress"),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = uploadingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${(uploadProgress * 100).toInt().coerceIn(0, 100)}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                LinearProgressIndicator(
                    progress = { uploadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }
        }

        attachments.forEach { item ->
            val icon = when (item.kind) {
                "VIDEO" -> Icons.Outlined.VideoLibrary
                "AUDIO" -> Icons.Outlined.AudioFile
                else -> Icons.Outlined.AttachFile
            }
            val isDownloadingThis = downloadingUrl == item.url
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                        shape = MaterialTheme.shapes.medium,
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = item.fileName,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = item.sizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    IconButton(
                        onClick = {
                            downloadingUrl = item.url
                            ChatFileHelper.downloadAndOpenFile(
                                context = context,
                                url = item.url,
                                filename = item.fileName,
                                mimeType = item.mimeType,
                            ) { downloading, feedback ->
                                if (!downloading && downloadingUrl == item.url) {
                                    downloadingUrl = null
                                }
                                if (!feedback.isNullOrBlank()) {
                                    Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = !isDownloadingThis,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        if (isDownloadingThis) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = tr("Descarregar ou abrir ficheiro"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { onRemoveAttachment(item) },
                        enabled = enabled,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = tr("Remover anexo"),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
