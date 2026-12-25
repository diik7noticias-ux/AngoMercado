package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FormatColorFill
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ThemeModePreference
import com.example.i18n.tr
import com.example.i18n.trFormat
import com.example.ui.theme.KonexaoThemeCatalog
import com.example.ui.theme.KonexaoThemeVisualSpec
import com.example.ui.theme.resolveKonexaoThemeSpec

@Composable
fun KonexaoThemePickerDialog(
    currentThemeId: String,
    currentThemeMode: String,
    onDismiss: () -> Unit,
    onApplyTheme: (themeId: String, themeMode: String) -> Unit,
) {
    var selectedThemeId by remember(currentThemeId) { mutableStateOf(currentThemeId) }
    var selectedThemeMode by remember(currentThemeMode) { mutableStateOf(currentThemeMode) }
    val previewSpec = remember(selectedThemeId) { resolveKonexaoThemeSpec(selectedThemeId) }
    val systemDark = isSystemInDarkTheme()
    val previewIsDark = when (selectedThemeMode) {
        ThemeModePreference.DARK -> true
        ThemeModePreference.LIGHT -> false
        else -> systemDark
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 420.dp)
                .testTag("theme_picker_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatColorFill,
                    contentDescription = tr("Altere o seu tema"),
                    tint = previewSpec.accentColor,
                    modifier = Modifier.size(30.dp),
                )
                Text(
                    text = tr("Altere o seu tema"),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = tr("Escolha um visual que combine consigo. As alterações são aplicadas instantaneamente."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )

                ThemePhoneMiniMockup(
                    spec = previewSpec,
                    isDarkPreview = previewIsDark,
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KonexaoThemeCatalog.forEach { spec ->
                            val isSelected = spec.id == selectedThemeId
                            val scale by animateFloatAsState(
                                targetValue = if (isSelected) 1.12f else 1f,
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 1400f),
                                label = "swatch_scale_${spec.id}",
                            )
                            val swatchContentDesc = trFormat("Tema %s", tr(spec.title))
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(CircleShape)
                                    .clickable { selectedThemeId = spec.id }
                                    .semantics { contentDescription = swatchContentDesc }
                                    .testTag("theme_swatch_${spec.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(spec.gradientColors))
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    width = 3.dp,
                                                    color = Color(0xFFF59E0B),
                                                    shape = CircleShape,
                                                )
                                            } else {
                                                Modifier.border(
                                                    width = 1.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant,
                                                    shape = CircleShape,
                                                )
                                            },
                                        ),
                                )
                            }
                        }
                    }
                    Text(
                        text = "${tr(previewSpec.title)} • ${tr(previewSpec.subtitle)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = previewSpec.accentColor,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = selectedThemeMode == ThemeModePreference.LIGHT,
                        onClick = { selectedThemeMode = ThemeModePreference.LIGHT },
                        label = { Text(tr("Claro"), fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Outlined.LightMode, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = previewSpec.accentColor.copy(alpha = 0.16f),
                            selectedLabelColor = previewSpec.accentColor,
                            selectedLeadingIconColor = previewSpec.accentColor,
                        ),
                        modifier = Modifier.testTag("theme_picker_mode_light"),
                    )
                    FilterChip(
                        selected = selectedThemeMode == ThemeModePreference.DARK,
                        onClick = { selectedThemeMode = ThemeModePreference.DARK },
                        label = { Text(tr("Escuro"), fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Outlined.DarkMode, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = previewSpec.accentColor.copy(alpha = 0.16f),
                            selectedLabelColor = previewSpec.accentColor,
                            selectedLeadingIconColor = previewSpec.accentColor,
                        ),
                        modifier = Modifier.testTag("theme_picker_mode_dark"),
                    )
                    FilterChip(
                        selected = selectedThemeMode == ThemeModePreference.SYSTEM,
                        onClick = { selectedThemeMode = ThemeModePreference.SYSTEM },
                        label = { Text(tr("Auto"), fontSize = 12.sp) },
                        leadingIcon = {
                            Icon(Icons.Outlined.BrightnessAuto, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = previewSpec.accentColor.copy(alpha = 0.16f),
                            selectedLabelColor = previewSpec.accentColor,
                            selectedLeadingIconColor = previewSpec.accentColor,
                        ),
                        modifier = Modifier.testTag("theme_picker_mode_system"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("theme_picker_cancel"),
                    ) {
                        Text(tr("Cancelar"))
                    }
                    Button(
                        onClick = { onApplyTheme(selectedThemeId, selectedThemeMode) },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = previewSpec.accentColor,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .minimumInteractiveComponentSize()
                            .testTag("theme_picker_apply"),
                    ) {
                        Text(tr("Aplicar"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePhoneMiniMockup(
    spec: KonexaoThemeVisualSpec,
    isDarkPreview: Boolean,
) {
    val palette = if (isDarkPreview) spec.darkColors else spec.lightColors
    val gradient = Brush.linearGradient(spec.gradientColors)
    val frameColor = Color(0xFF1A1733)
    val cardLineMuted = palette.onSurfaceVariant.copy(alpha = 0.18f)

    Box(
        modifier = Modifier
            .width(172.dp)
            .height(262.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(frameColor)
            .padding(5.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(palette.background),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .background(gradient)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(36.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(frameColor.copy(alpha = 0.55f)),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.92f)),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.92f)),
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.92f)),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(gradient)
                        .padding(10.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.92f)),
                        )
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(9.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .width(34.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.85f)),
                    )
                }

                repeat(2) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.6.dp, palette.outlineVariant, RoundedCornerShape(10.dp)),
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary.copy(alpha = 0.25f)),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .width(68.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(cardLineMuted),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(cardLineMuted),
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = palette.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(5) { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (idx == 2) 13.dp else 9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 2) palette.primary else cardLineMuted,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KonexaoApplyingThemeOverlay(
    visible: Boolean,
    themeId: String?,
) {
    val spec = remember(themeId) { resolveKonexaoThemeSpec(themeId.orEmpty()) }
    val transition = rememberInfiniteTransition(label = "applying_theme_pulse")
    val pulseScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val iconTilt by transition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "icon_tilt",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)),
        exit = fadeOut(tween(240)) + scaleOut(targetScale = 1.04f, animationSpec = tween(220)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(enabled = false, onClick = {})
                .testTag("applying_theme_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .widthIn(max = 280.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                            }
                            .clip(CircleShape)
                            .background(Brush.linearGradient(spec.gradientColors)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatColorFill,
                            contentDescription = tr("A aplicar tema"),
                            tint = Color.White,
                            modifier = Modifier
                                .size(30.dp)
                                .graphicsLayer { rotationZ = iconTilt },
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = tr("Aplicando tema..."),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = tr(spec.title),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = spec.accentColor,
                        )
                    }
                    LinearProgressIndicator(
                        color = spec.accentColor,
                        trackColor = spec.accentColor.copy(alpha = 0.18f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
            }
        }
    }
}
