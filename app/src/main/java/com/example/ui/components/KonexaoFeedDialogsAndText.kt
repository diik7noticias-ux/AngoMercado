package com.example.ui.components

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.ProductEntity
import com.example.data.ProductRepository
import com.example.data.SocialFeedPostEntity
import com.example.data.SponsorScope
import com.example.i18n.AppI18n
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppLanguage
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.util.FormatUtils
import com.example.util.PublishAttachmentCodec
import com.example.util.PublishFileAttachment
import java.util.Locale
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullScreenImageViewer(
    filenames: List<String>,
    initialIndex: Int = 0,
    repository: ProductRepository,
    remoteFallbackPathPrefix: String = "",
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { filenames.size }, initialPage = initialIndex.coerceIn(0, (filenames.size - 1).coerceAtLeast(0)))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val filename = filenames[page]
                val modelData = remember(filename, remoteFallbackPathPrefix) {
                    resolveImageModel(filename, repository, remoteFallbackPathPrefix)
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (modelData != null) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(modelData).crossfade(false).build(),
                            contentDescription = tr("Imagem em tela cheia"),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                ) {
                    Text(
                        text = "${pagerState.currentPage + 1} / ${filenames.size}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                        .testTag("fullscreen_image_close"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = tr("Fechar"),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

private data class TranslationLanguageOption(
    val code: String,
    val label: String,
)

private fun detectPublicationLanguage(text: String): String {
    val sample = text.lowercase(Locale.ROOT)
    if (sample.isBlank()) return "pt"
    val words = Regex("[\\p{L}']+").findAll(sample).map { it.value }.toList()
    val wordSet = words.groupingBy { it }.eachCount()

    val ptWords = setOf(
        "não", "para", "com", "uma", "que", "está", "você", "mais", "como", "por", "dos", "das",
        "seu", "sua", "seus", "suas", "também", "quando", "sobre", "entre", "muito", "pelo", "pela",
        "isso", "este", "esta", "aqui", "onde", "todos", "pode", "fazer", "tem", "são", "foi",
    )
    val frWords = setOf(
        "les", "des", "une", "est", "dans", "pour", "pas", "vous", "être", "avec", "sur", "plus",
        "nous", "tout", "mais", "sont", "cette", "ces", "par", "qui", "que", "aux", "son", "ses",
        "peut", "faire", "comment", "très", "souvent", "sans", "donne", "aussi", "leur", "quand",
    )
    val enWords = setOf(
        "the", "and", "is", "are", "this", "that", "with", "from", "how", "could", "your", "have",
        "for", "not", "you", "will", "about", "what", "when", "they", "their", "more", "than", "into",
        "has", "was", "were", "can", "many", "yet", "would", "shift", "story", "facts", "plans",
    )

    var ptScore = ptWords.sumOf { wordSet[it] ?: 0 } * 2
    var frScore = frWords.sumOf { wordSet[it] ?: 0 } * 2
    var enScore = enWords.sumOf { wordSet[it] ?: 0 } * 2

    if (Regex("[ãõç]").containsMatchIn(sample)) ptScore += 4
    if (Regex("[èêàùœîôëï]").containsMatchIn(sample)) frScore += 4
    if (sample.contains("l'") || sample.contains("d'") || sample.contains("n'") || sample.contains("qu'")) frScore += 3
    if (sample.contains("ção") || sample.contains("ções") || sample.contains("inho")) ptScore += 4
    if (sample.contains("the ") || sample.contains("'s ")) enScore += 3

    return when {
        frScore > ptScore && frScore >= enScore && frScore > 0 -> "fr"
        enScore > ptScore && enScore > frScore -> "en"
        else -> "pt"
    }
}

private fun targetTranslationLanguages(detectedCode: String): List<TranslationLanguageOption> = when (detectedCode) {
    "fr" -> listOf(
        TranslationLanguageOption("pt", "Português"),
        TranslationLanguageOption("en", "Inglês"),
    )
    "en" -> listOf(
        TranslationLanguageOption("pt", "Português"),
        TranslationLanguageOption("fr", "Francês"),
    )
    else -> listOf(
        TranslationLanguageOption("fr", "Francês"),
        TranslationLanguageOption("en", "Inglês"),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicationOptionsDialog(
    title: String,
    text: String,
    repository: ProductRepository? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val detectedLangCode = remember(title, text) { detectPublicationLanguage("$title $text") }
    val detectedLangPtName = remember(detectedLangCode) {
        when (detectedLangCode) {
            "fr" -> "Francês"
            "en" -> "Inglês"
            else -> "Português"
        }
    }
    val detectedLangLabel = tr(detectedLangPtName)
    val targetOptions = remember(detectedLangCode) { targetTranslationLanguages(detectedLangCode) }
    var translatedTitle by remember { mutableStateOf<String?>(null) }
    var translatedText by remember { mutableStateOf<String?>(null) }
    var translatedLangPtName by remember { mutableStateOf<String?>(null) }
    var translatedLangCode by remember { mutableStateOf<String?>(null) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var isTranslating by remember { mutableStateOf(false) }
    var translationError by remember { mutableStateOf<String?>(null) }
    var isSpeaking by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsInitFailed by remember { mutableStateOf(false) }
    var pendingSpeak by remember { mutableStateOf(false) }

    fun requestTranslation(option: TranslationLanguageOption) {
        val repo = repository
        if (repo == null) {
            translationError = AppI18n.get("Serviço de tradução indisponível neste ecrã.", currentLanguage)
            return
        }
        isTranslating = true
        showLanguagePicker = false
        translationError = null
        coroutineScope.launch {
            val res = repo.translatePublicationText(
                title = title,
                text = text,
                targetLanguage = option.label,
            )
            isTranslating = false
            res.onSuccess { (tTitle, tBody) ->
                translatedTitle = tTitle.takeIf { it.isNotBlank() }
                translatedText = tBody.ifBlank { text }
                translatedLangPtName = option.label
                translatedLangCode = option.code
                translationError = null
            }.onFailure { err ->
                val rawMsg = err.message.orEmpty()
                translationError = when {
                    rawMsg.contains("Failed to connect", ignoreCase = true) ||
                        rawMsg.contains("Unable to resolve host", ignoreCase = true) ||
                        rawMsg.contains("timeout", ignoreCase = true) ||
                        rawMsg.contains("supabase.co", ignoreCase = true) ->
                        AppI18n.get("Sem ligação ao servidor de tradução. Verifique a sua internet e tente novamente.", currentLanguage)
                    rawMsg.isNotBlank() -> AppI18n.translateDynamic(rawMsg, currentLanguage)
                    else -> AppI18n.get("Não foi possível traduzir agora.", currentLanguage)
                }
            }
        }
    }

    fun currentSpeechText(): String {
        val spokenTitle = (translatedTitle ?: title).trim()
        val spokenBody = (translatedText ?: text).trim()
        return listOf(spokenTitle, spokenBody)
            .filter { it.isNotBlank() }
            .joinToString(". ")
            .replace("📌 Fonte:", "${AppI18n.get("Fonte", currentLanguage)}:")
    }

    fun applyTtsLanguage(engine: TextToSpeech, langCode: String) {
        val locales = when (langCode) {
            "fr" -> listOf(Locale.FRENCH, Locale.FRANCE, AppLanguage.localeFor(currentLanguage), Locale.getDefault())
            "en" -> listOf(Locale.ENGLISH, Locale.US, Locale.UK, AppLanguage.localeFor(currentLanguage), Locale.getDefault())
            else -> listOf(Locale("pt", "AO"), Locale("pt", "PT"), Locale("pt", "BR"), Locale.getDefault())
        }
        for (loc in locales) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                break
            }
        }
    }

    val ttsInstance = remember(context) {
        var engineRef: TextToSpeech? = null
        val engine = TextToSpeech(context.applicationContext) { status ->
            mainHandler.post {
                if (status == TextToSpeech.SUCCESS) {
                    val engineObj = engineRef ?: return@post
                    applyTtsLanguage(engineObj, translatedLangCode ?: detectedLangCode)
                    engineObj.setOnUtteranceProgressListener(
                        object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {
                                mainHandler.post { isSpeaking = true }
                            }

                            override fun onDone(utteranceId: String?) {
                                mainHandler.post { isSpeaking = false }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                mainHandler.post { isSpeaking = false }
                            }

                            override fun onError(utteranceId: String?, errorCode: Int) {
                                mainHandler.post { isSpeaking = false }
                            }
                        },
                    )
                    ttsReady = true
                    ttsInitFailed = false
                    if (pendingSpeak) {
                        pendingSpeak = false
                        val fullSpeech = currentSpeechText()
                        if (fullSpeech.isNotBlank()) {
                            val utteranceId = "konexao_tts_${SystemClock.uptimeMillis()}"
                            val res = engineObj.speak(fullSpeech, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                            isSpeaking = res != TextToSpeech.ERROR
                        }
                    }
                } else {
                    ttsReady = false
                    ttsInitFailed = true
                    pendingSpeak = false
                }
            }
        }
        engineRef = engine
        engine
    }

    DisposableEffect(ttsInstance) {
        onDispose {
            runCatching {
                ttsInstance.stop()
                ttsInstance.shutdown()
            }
        }
    }

    fun stopAudio() {
        pendingSpeak = false
        runCatching { ttsInstance.stop() }
        isSpeaking = false
    }

    fun speakPublication() {
        if (ttsInitFailed) {
            Toast.makeText(context, AppI18n.get("Leitor de áudio não disponível neste aparelho.", currentLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        if (!ttsReady) {
            pendingSpeak = true
            Toast.makeText(context, AppI18n.get("A iniciar leitor de áudio...", currentLanguage), Toast.LENGTH_SHORT).show()
            return
        }
        val fullSpeech = currentSpeechText()
        if (fullSpeech.isBlank()) return

        applyTtsLanguage(ttsInstance, translatedLangCode ?: detectedLangCode)
        val utteranceId = "konexao_tts_${SystemClock.uptimeMillis()}"
        val res = ttsInstance.speak(fullSpeech, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (res == TextToSpeech.ERROR) {
            isSpeaking = false
            Toast.makeText(context, AppI18n.get("Não foi possível reproduzir o áudio neste aparelho.", currentLanguage), Toast.LENGTH_SHORT).show()
        } else {
            isSpeaking = true
        }
    }

    AlertDialog(
        onDismissRequest = {
            stopAudio()
            onDismiss()
        },
        title = { Text(tr("Opções da Publicação")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val activeTitle = translatedTitle ?: title
                val activeText = translatedText ?: text
                if (activeTitle.isNotBlank()) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (activeText.isNotBlank()) {
                    Text(
                        text = activeText,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (translatedText != null) {
                    Text(
                        text = if (!translatedLangPtName.isNullOrBlank()) {
                            trFormat("Traduzido de %s para %s", detectedLangLabel, tr(translatedLangPtName!!))
                        } else {
                            tr("Traduzido automaticamente via Konexão IA")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (showLanguagePicker && !isTranslating) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = trFormat("Idioma detetado: %s. Traduzir para:", detectedLangLabel),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                targetOptions.forEach { opt ->
                                    OutlinedButton(
                                        onClick = { requestTranslation(opt) },
                                        shape = RoundedCornerShape(999.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("post_options_translate_${opt.code}"),
                                    ) {
                                        Text(
                                            text = tr(opt.label),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (!translationError.isNullOrBlank()) {
                    Text(
                        text = translationError!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    TextButton(
                        onClick = {
                            if (isSpeaking) stopAudio() else speakPublication()
                        },
                        modifier = Modifier.testTag("post_options_listen_audio"),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Outlined.Stop else Icons.Outlined.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isSpeaking) tr("Parar áudio") else tr("Ouvir áudio"))
                    }
                    TextButton(
                        enabled = !isTranslating,
                        onClick = {
                            if (translatedText != null) {
                                translatedTitle = null
                                translatedText = null
                                translatedLangPtName = null
                                translatedLangCode = null
                                showLanguagePicker = false
                                translationError = null
                            } else {
                                translationError = null
                                showLanguagePicker = !showLanguagePicker
                            }
                        },
                        modifier = Modifier.testTag("post_options_translate"),
                    ) {
                        if (isTranslating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("A traduzir..."))
                        } else {
                            Text(if (translatedText == null) tr("Traduzir") else tr("Original"))
                        }
                    }
                    TextButton(
                        onClick = {
                            val toCopy = listOf(activeTitle.trim(), activeText.trim())
                                .filter { it.isNotBlank() }
                                .joinToString("\n\n")
                            clipboardManager.setText(AnnotatedString(toCopy))
                            Toast.makeText(context, AppI18n.get("Texto copiado para a área de transferência!", currentLanguage), Toast.LENGTH_SHORT).show()
                            stopAudio()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("post_options_copy"),
                    ) {
                        Text(tr("Copiar"))
                    }
                    TextButton(
                        onClick = {
                            stopAudio()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("post_options_close"),
                    ) {
                        Text(tr("Fechar"))
                    }
                }
            }
        },
        confirmButton = {},
    )
}

private val CLICKABLE_URL_REGEX = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)

@Composable
fun LinkifiedText(
    text: String,
    style: TextStyle,
    color: Color,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    val uriHandler = LocalUriHandler.current
    val annotated = remember(text, linkColor, currentLanguage) {
        buildAnnotatedString {
            append(text)
            CLICKABLE_URL_REGEX.findAll(text).forEach { match ->
                var end = match.range.last + 1
                while (end > match.range.first && text[end - 1] in setOf('.', ',', ';', ':', '!', '?', ')', ']')) {
                    end--
                }
                if (end > match.range.first) {
                    val cleanUrl = text.substring(match.range.first, end)
                    addLink(
                        url = LinkAnnotation.Url(
                            url = cleanUrl,
                            styles = TextLinkStyles(
                                style = SpanStyle(
                                    color = linkColor,
                                    textDecoration = TextDecoration.Underline,
                                    fontWeight = FontWeight.Medium,
                                ),
                            ),
                            linkInteractionListener = LinkInteractionListener { link ->
                                val target = (link as? LinkAnnotation.Url)?.url ?: cleanUrl
                                runCatching { uriHandler.openUri(target) }.onFailure {
                                    Toast.makeText(context, AppI18n.get("Não foi possível abrir o link.", currentLanguage), Toast.LENGTH_SHORT).show()
                                }
                            },
                        ),
                        start = match.range.first,
                        end = end,
                    )
                }
            }
        }
    }
    Text(
        text = annotated,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier,
    )
}

@Composable
fun PublishAttachmentFeedCard(
    attachment: PublishFileAttachment,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    repository: ProductRepository? = null,
    modifier: Modifier = Modifier,
) {
    SmartMediaView(
        mediaUrlOrFilename = attachment.url,
        repository = repository,
        thumbnailPath = attachment.thumbnailUrl,
        mimeType = attachment.mimeType,
        displayFileName = attachment.fileName,
        modifier = modifier.testTag("publish_attachment_card"),
    )
}

@Composable
fun ExpandableTextWithCopyTranslate(
    text: String,
    modifier: Modifier = Modifier,
    linkColor: Color = MaterialTheme.colorScheme.primary,
    title: String = "",
    titleStyle: TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp),
    repository: ProductRepository? = null,
    showAttachmentsInline: Boolean = false,
    onOpenDetails: (() -> Unit)? = null,
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }

    val parsed = remember(text) { PublishAttachmentCodec.extract(text) }
    val displayTitle = remember(title, parsed) {
        PublishAttachmentCodec.cleanTitleIfAutoAttachment(title, parsed)
    }
    val cleanText = parsed.cleanText
    val dialogBody = remember(parsed) {
        cleanText.ifBlank {
            parsed.attachments.joinToString("\n\n") { "${it.fileName} (${it.sizeLabel})" }
        }
    }

    if (showDialog) {
        PublicationOptionsDialog(
            title = displayTitle,
            text = dialogBody,
            repository = repository,
            onDismiss = { showDialog = false },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(stiffness = Spring.StiffnessHigh)),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (displayTitle.isNotBlank() || cleanText.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(displayTitle, cleanText) {
                        detectTapGestures(
                            onTap = {
                                if (cleanText.isNotBlank()) {
                                    isExpanded = !isExpanded
                                }
                            },
                            onLongPress = { showDialog = true },
                        )
                    }
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (displayTitle.isNotBlank()) {
                    Text(
                        text = displayTitle,
                        style = titleStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (cleanText.isNotBlank()) {
                    LinkifiedText(
                        text = cleanText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 22.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        linkColor = linkColor,
                        maxLines = if (isExpanded) Int.MAX_VALUE else if (displayTitle.isBlank()) 3 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (cleanText.length > 70 || cleanText.lines().size > 2) {
                        Text(
                            text = if (isExpanded) tr("Ver menos ▲") else tr("Ver mais ▼"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = linkColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { isExpanded = !isExpanded }
                                .padding(top = 2.dp, end = 6.dp),
                        )
                    }
                }
            }
        }

        if (showAttachmentsInline && parsed.attachments.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                parsed.attachments.forEach { attachment ->
                    PublishAttachmentFeedCard(
                        attachment = attachment,
                        accentColor = linkColor,
                        repository = repository,
                    )
                }
            }
        }
    }
}

data class BoostPublicationTarget(
    val id: String,
    val title: String,
    val isProduct: Boolean,
)

@Composable
fun KonexaoEditProductDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onSave: (
        newTitle: String,
        newCleanDescription: String,
        newPriceKwanza: Long,
        newPriceOnRequest: Boolean,
        newIsNegotiable: Boolean,
    ) -> Unit,
) {
    val parsed = remember(product.description) { PublishAttachmentCodec.extract(product.description) }
    var title by remember(product.id) { mutableStateOf(product.title) }
    var description by remember(product.id) { mutableStateOf(parsed.cleanText) }
    var priceText by remember(product.id) {
        mutableStateOf(if (product.priceOnRequest || product.priceKwanza <= 0L) "" else product.priceKwanza.toString())
    }
    var priceOnRequest by remember(product.id) { mutableStateOf(product.priceOnRequest) }
    var isNegotiable by remember(product.id) { mutableStateOf(product.isNegotiable) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Editar Publicação")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(tr("Título")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("edit_product_title_input"),
                )
                if (!priceOnRequest) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input -> priceText = input.filter { it.isDigit() }.take(12) },
                        label = { Text(tr("Preço (Kz)")) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("edit_product_price_input"),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { priceOnRequest = !priceOnRequest },
                ) {
                    Checkbox(checked = priceOnRequest, onCheckedChange = { priceOnRequest = it })
                    Text(tr("Preço sob consulta"))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isNegotiable = !isNegotiable },
                ) {
                    Checkbox(checked = isNegotiable, onCheckedChange = { isNegotiable = it })
                    Text(tr("Negociável"))
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(tr("Descrição")) },
                    minLines = 3,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("edit_product_desc_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = priceText.toLongOrNull() ?: 0L
                    onSave(title, description, parsedPrice, priceOnRequest, isNegotiable)
                },
                enabled = title.trim().isNotBlank(),
                modifier = Modifier.testTag("edit_product_save_button"),
            ) {
                Text(tr("Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"))
            }
        },
    )
}

@Composable
fun KonexaoEditSocialPostDialog(
    post: SocialFeedPostEntity,
    onDismiss: () -> Unit,
    onSave: (newTitle: String, newCleanDescription: String) -> Unit,
) {
    val parsed = remember(post.description) { PublishAttachmentCodec.extract(post.description) }
    val legacyTitle = remember(post.title, parsed) {
        PublishAttachmentCodec.cleanTitleIfAutoAttachment(post.title, parsed).trim()
    }
    var description by remember(post.id) {
        mutableStateOf(
            when {
                legacyTitle.isNotBlank() && parsed.cleanText.isNotBlank() -> "$legacyTitle\n${parsed.cleanText}"
                parsed.cleanText.isNotBlank() -> parsed.cleanText
                else -> legacyTitle
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Editar Publicação")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(tr("Texto livre da publicação")) },
                    minLines = 4,
                    maxLines = 8,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().testTag("edit_social_desc_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave("", description) },
                enabled = description.trim().isNotBlank() || parsed.attachments.isNotEmpty(),
                modifier = Modifier.testTag("edit_social_save_button"),
            ) {
                Text(tr("Guardar"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Cancelar"))
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KonexaoBoostSponsorDialog(
    target: BoostPublicationTarget,
    walletBalanceKz: Long,
    isStoreAccount: Boolean,
    isVerifiedAccount: Boolean,
    onDismiss: () -> Unit,
    onGoToWalletOrTopUp: () -> Unit,
    onBoostItemWithWallet: (
        targetId: String,
        isProduct: Boolean,
        scope: String,
        days: Int,
        onResult: (Result<Unit>) -> Unit,
    ) -> Unit,
) {
    val context = LocalContext.current
    val currentLanguage = LocalAppLanguage.current
    var selectedScope by remember(target.id) { mutableStateOf(SponsorScope.LOCAL) }
    var selectedDays by remember(target.id) { mutableIntStateOf(1) }
    var isBoosting by remember(target.id) { mutableStateOf(false) }

    val cost = ProductRepository.boostCostForScopeAndDays(selectedScope, selectedDays)
    val hasEnough = walletBalanceKz >= cost

    AlertDialog(
        onDismissRequest = { if (!isBoosting) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Outlined.LocalFireDepartment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
        title = { Text(tr("Patrocinar Publicação")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = target.title.ifBlank { tr("Publicação Konexão") },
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
                            label = {
                                Text(
                                    if (days == 1) {
                                        trFormat("%d dia • %s", days, FormatUtils.formatDt(dCost))
                                    } else {
                                        trFormat("%d dias • %s", days, FormatUtils.formatDt(dCost))
                                    },
                                )
                            },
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
                            else -> tr("Saldo insuficiente. Carregue a sua carteira para patrocinar.")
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
                                onDismiss()
                                Toast.makeText(context, AppI18n.get("Publicação patrocinada!", currentLanguage), Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                val msg = err.message?.let { AppI18n.translateDynamic(it, currentLanguage) }
                                    ?: AppI18n.get("Erro ao patrocinar.", currentLanguage)
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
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
                        onDismiss()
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
            TextButton(onClick = onDismiss, enabled = !isBoosting) {
                Text(tr("Cancelar"))
            }
        },
    )
}
