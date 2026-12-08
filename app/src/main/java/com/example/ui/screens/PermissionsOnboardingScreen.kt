package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

private data class OnboardingPermissionItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val granted: Boolean,
)

@Composable
fun PermissionsOnboardingScreen(
    onProximityPermissionsUpdated: () -> Unit = {},
    onCompleteOnboarding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentStep by remember { mutableIntStateOf(0) }
    var permissionCheckTick by remember { mutableIntStateOf(0) }
    var openedBatterySettings by remember { mutableStateOf(false) }
    var isBatteryIgnored by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    var hasAutoCompletedBattery by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionCheckTick += 1
                isBatteryIgnored = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isBatteryIgnored, openedBatterySettings, currentStep) {
        if (currentStep == 2 && openedBatterySettings && isBatteryIgnored && !hasAutoCompletedBattery) {
            hasAutoCompletedBattery = true
            delay(450L)
            onCompleteOnboarding()
        }
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep = (currentStep - 1).coerceAtLeast(0)
    }

    val basicPermissions = remember {
        buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val proximityPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            }
        }.toTypedArray()
    }

    val basicPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionCheckTick += 1
        currentStep = 1
    }

    val proximityPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionCheckTick += 1
        onProximityPermissionsUpdated()
        currentStep = 2
    }

    val basicAllGranted = remember(permissionCheckTick) {
        basicPermissions.all { isGranted(context, it) }
    }
    val proximityAllGranted = remember(permissionCheckTick) {
        proximityPermissions.all { isGranted(context, it) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Cabeçalho com voltar, indicador de passo 1..3 e botão de pular discreto
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (currentStep > 0) {
                    IconButton(
                        onClick = { currentStep = (currentStep - 1).coerceAtLeast(0) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Voltar ao passo anterior",
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Passo ${currentStep + 1} de 3",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) { stepIndex ->
                            val isActive = stepIndex == currentStep
                            val isDone = stepIndex < currentStep
                            val width by animateDpAsState(
                                targetValue = if (isActive) 28.dp else 10.dp,
                                animationSpec = spring(),
                                label = "step_dot_width_$stepIndex",
                            )
                            val color by animateColorAsState(
                                targetValue = when {
                                    isActive -> MaterialTheme.colorScheme.primary
                                    isDone -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                label = "step_dot_color_$stepIndex",
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(width)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                        }
                    }
                }

                TextButton(
                    onClick = onCompleteOnboarding,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_skip_button"),
                ) {
                    Text("Depois")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    if (targetState > initialState) {
                        (fadeIn() + slideInHorizontally { it / 3 })
                            .togetherWith(fadeOut() + slideOutHorizontally { -it / 3 })
                    } else {
                        (fadeIn() + slideInHorizontally { -it / 3 })
                            .togetherWith(fadeOut() + slideOutHorizontally { it / 3 })
                    }
                },
                label = "onboarding_step_content",
                modifier = Modifier.weight(1f),
            ) { step ->
                when (step) {
                    0 -> OnboardingStepBody(
                        heroIcon = Icons.Filled.Security,
                        heroColor = MaterialTheme.colorScheme.primary,
                        title = "Permissões Básicas",
                        subtitle = "Para publicar produtos, gravar notas de voz e receber alertas em tempo real na Konexão.",
                        items = listOf(
                            OnboardingPermissionItem(
                                title = "Câmara",
                                description = "Fotografar produtos e registar documentos de verificação.",
                                icon = Icons.Outlined.CameraAlt,
                                granted = isGranted(context, Manifest.permission.CAMERA),
                            ),
                            OnboardingPermissionItem(
                                title = "Microfone",
                                description = "Enviar mensagens de voz rápidas no chat.",
                                icon = Icons.Outlined.Mic,
                                granted = isGranted(context, Manifest.permission.RECORD_AUDIO),
                            ),
                            OnboardingPermissionItem(
                                title = "Notificações",
                                description = "Receber novas mensagens, comentários e encomendas.",
                                icon = Icons.Outlined.NotificationsActive,
                                granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    true
                                },
                            ),
                        ),
                    )

                    1 -> OnboardingStepBody(
                        heroIcon = Icons.Filled.BluetoothConnected,
                        heroColor = Color(0xFF0EA5E9),
                        title = "Proximidade e Modo Offline",
                        subtitle = "Aproxime o seu negócio dos clientes perto de si e mantenha o Bluetooth P2P pronto quando ficar sem internet.",
                        items = listOf(
                            OnboardingPermissionItem(
                                title = "Localização",
                                description = "Mostrar ofertas e publicações da sua província e município.",
                                icon = Icons.Outlined.LocationOn,
                                granted = isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION),
                            ),
                            OnboardingPermissionItem(
                                title = "Bluetooth P2P",
                                description = "Ativa comunicação local direta quando não houver ligação à internet.",
                                icon = Icons.Filled.BluetoothConnected,
                                granted = hasAllBluetoothPermissions(context),
                            ),
                        ),
                    )

                    else -> OnboardingStepBody(
                        heroIcon = Icons.Filled.BatteryChargingFull,
                        heroColor = Color(0xFF16A34A),
                        title = "Execução em Segundo Plano",
                        subtitle = "O aplicativo precisa de correr em segundo plano sem ser fechado pelo sistema para entregar mensagens, sincronizar publicações e manter a rede offline ativa.",
                        items = listOf(
                            OnboardingPermissionItem(
                                title = "Otimização de Bateria",
                                description = if (isBatteryIgnored) {
                                    "Otimização já desativada. A Konexão pode trabalhar livremente em segundo plano."
                                } else {
                                    "Toque em \"Permitir Bateria\" abaixo e autorize sem restrições para evitar falhas de entrega."
                                },
                                icon = Icons.Filled.BatteryChargingFull,
                                granted = isBatteryIgnored,
                            ),
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Rodapé de ações do passo atual
            when (currentStep) {
                0 -> {
                    Button(
                        onClick = {
                            if (basicAllGranted) {
                                currentStep = 1
                            } else {
                                basicPermissionsLauncher.launch(basicPermissions)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_step1_action"),
                    ) {
                        Text(
                            text = if (basicAllGranted) "Continuar" else "Permitir Permissões Básicas",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                1 -> {
                    Button(
                        onClick = {
                            if (proximityAllGranted) {
                                onProximityPermissionsUpdated()
                                currentStep = 2
                            } else {
                                proximityPermissionsLauncher.launch(proximityPermissions)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("onboarding_step2_action"),
                    ) {
                        Text(
                            text = if (proximityAllGranted) "Continuar" else "Permitir Proximidade",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (isBatteryIgnored) {
                                    onCompleteOnboarding()
                                } else {
                                    openedBatterySettings = true
                                    openBatteryOptimizationSettings(context)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("onboarding_allow_battery_button"),
                        ) {
                            Icon(
                                imageVector = if (isBatteryIgnored) {
                                    Icons.Filled.CheckCircle
                                } else {
                                    Icons.Filled.BatteryChargingFull
                                },
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isBatteryIgnored) {
                                    "Concluir e Entrar na Konexão"
                                } else {
                                    "Permitir Bateria"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        if (!isBatteryIgnored) {
                            OutlinedButton(
                                onClick = onCompleteOnboarding,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("onboarding_finish_anyway_button"),
                            ) {
                                Text("Concluir agora")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepBody(
    heroIcon: ImageVector,
    heroColor: Color,
    title: String,
    subtitle: String,
    items: List<OnboardingPermissionItem>,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(heroColor.copy(alpha = 0.14f))
                .border(2.dp, heroColor.copy(alpha = 0.35f), CircleShape),
        ) {
            Icon(
                imageVector = heroIcon,
                contentDescription = title,
                tint = heroColor,
                modifier = Modifier.size(46.dp),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Spacer(modifier = Modifier.height(22.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (item.granted) {
                                Color(0xFF16A34A).copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            },
                            shape = RoundedCornerShape(16.dp),
                        ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (item.granted) {
                                Color(0xFF16A34A).copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.size(42.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = if (item.granted) {
                                        Color(0xFF16A34A)
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (item.granted) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "${item.title} concedida",
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

private fun isGranted(context: Context, permission: String): Boolean {
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

private fun hasAllBluetoothPermissions(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        isGranted(context, Manifest.permission.BLUETOOTH_SCAN) &&
            isGranted(context, Manifest.permission.BLUETOOTH_CONNECT) &&
            isGranted(context, Manifest.permission.BLUETOOTH_ADVERTISE)
    } else {
        true
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = runCatching {
        context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    }.getOrNull() ?: return false
    return runCatching {
        pm.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrDefault(false)
}

@SuppressLint("BatteryLife")
private fun openBatteryOptimizationSettings(context: Context) {
    val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val openedDirect = runCatching {
        context.startActivity(directIntent)
        true
    }.getOrDefault(false)

    if (!openedDirect) {
        val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallbackIntent) }
    }
}
