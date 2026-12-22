package com.example

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeModePreference
import com.example.ui.AngoMercadoApp
import com.example.ui.AngoMercadoViewModel
import com.example.ui.theme.AngoMercadoTheme
import com.example.util.LocalNotificationHelper

class MainActivity : FragmentActivity() {

    private var appViewModel: AngoMercadoViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initResult = runCatching {
            ViewModelProvider(this)[AngoMercadoViewModel::class.java]
        }
        val resolvedViewModel = initResult.getOrNull()
        val initError = initResult.exceptionOrNull()
        if (initError != null) {
            Log.e("MainActivity", "Falha ao inicializar ViewModel principal", initError)
        }
        appViewModel = resolvedViewModel

        if (resolvedViewModel != null) {
            dispatchNotificationIntent(intent)
            resolvedViewModel.trackDeviceInstall()
        }

        setContent {
            if (resolvedViewModel == null) {
                AngoMercadoTheme {
                    StartupErrorFallbackScreen(
                        errorDetails = "Não foi possível preparar os dados locais neste dispositivo.",
                        onRetry = { recreate() },
                    )
                }
            } else {
                val themeMode by resolvedViewModel.themeModeState.collectAsStateWithLifecycle()
                val appColorTheme by resolvedViewModel.appColorThemeState.collectAsStateWithLifecycle()
                val darkTheme = when (themeMode) {
                    ThemeModePreference.LIGHT -> false
                    ThemeModePreference.DARK -> true
                    else -> isSystemInDarkTheme()
                }
                LaunchedEffect(Unit) {
                    dispatchNotificationIntent(intent)
                }
                AngoMercadoTheme(
                    darkTheme = darkTheme,
                    colorTheme = appColorTheme,
                ) {
                    AngoMercadoApp(viewModel = resolvedViewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchNotificationIntent(intent)
    }

    private fun dispatchNotificationIntent(intent: Intent?) {
        val vm = appViewModel ?: return
        if (intent == null) return
        runCatching {
            val dataUri = intent.data
            if (dataUri != null) {
                val safeIdRegex = Regex("^[A-Za-z0-9_.:-]{1,120}$")
                if (dataUri.scheme == "konexao" && dataUri.host == "open") {
                    val type = dataUri.getQueryParameter("type").orEmpty().lowercase()
                    val id = dataUri.getQueryParameter("id").orEmpty().trim()
                    if (safeIdRegex.matches(id)) {
                        val target = if (type == "product" || type == "produto") {
                            id
                        } else {
                            "SOCIAL:COMUNIDADE:$id"
                        }
                        vm.handleDeepLinkIntent(
                            targetProductId = target,
                            openComments = false,
                            notificationId = null,
                        )
                        intent.data = null
                        return@runCatching
                    }
                } else if (dataUri.scheme == "https" && dataUri.host.equals("konexao.vercel.app", ignoreCase = true)) {
                    val segments = dataUri.pathSegments
                    val prefix = segments.getOrNull(0).orEmpty().lowercase()
                    val id = segments.getOrNull(1).orEmpty().trim()
                    if (safeIdRegex.matches(id) && (prefix == "post" || prefix == "produto" || prefix == "item")) {
                        val target = when (prefix) {
                            "produto" -> id
                            "post" -> "SOCIAL:COMUNIDADE:$id"
                            else -> if (id.startsWith("social_", ignoreCase = true) || id.startsWith("post_", ignoreCase = true)) {
                                "SOCIAL:COMUNIDADE:$id"
                            } else {
                                id
                            }
                        }
                        vm.handleDeepLinkIntent(
                            targetProductId = target,
                            openComments = false,
                            notificationId = null,
                        )
                        intent.data = null
                        return@runCatching
                    }
                }
            }

            val targetId = intent.getStringExtra(LocalNotificationHelper.EXTRA_TARGET_PRODUCT_ID)
            val openComments = intent.getBooleanExtra(LocalNotificationHelper.EXTRA_OPEN_COMMENTS, false)
            val notifId = intent.getStringExtra(LocalNotificationHelper.EXTRA_NOTIFICATION_ID)
            if (!targetId.isNullOrBlank() || !notifId.isNullOrBlank()) {
                vm.handleDeepLinkIntent(
                    targetProductId = targetId,
                    openComments = openComments,
                    notificationId = notifId,
                )
                intent.removeExtra(LocalNotificationHelper.EXTRA_TARGET_PRODUCT_ID)
                intent.removeExtra(LocalNotificationHelper.EXTRA_OPEN_COMMENTS)
                intent.removeExtra(LocalNotificationHelper.EXTRA_NOTIFICATION_ID)
            }
        }.onFailure { err ->
            Log.w("MainActivity", "Falha ao processar deep link: ${err.message}")
        }
    }
}

@Composable
private fun StartupErrorFallbackScreen(
    errorDetails: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF1C2574),
                modifier = Modifier.size(72.dp),
                shadowElevation = 6.dp,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.konexao_logo_1796584253779),
                    contentDescription = "Logotipo konexão",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                text = "A preparar a konexão",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Ocorreu um contratempo ao iniciar o aplicativo neste dispositivo.\n\nDetalhe: $errorDetails",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onRetry,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Tentar Novamente")
            }
        }
    }
}
