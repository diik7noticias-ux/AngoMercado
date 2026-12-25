package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.MessageDeliveryStatus
import com.example.i18n.tr

/**
 * Indicador animado de estado de entrega das mensagens (sem spinner circular):
 * - SENDING: 3 pontos em onda horizontal (ou pausados suavemente quando offline).
 * - SENT: 1 visto neutro.
 * - DELIVERED: 2 vistos neutros.
 * - READ: 2 vistos com micro-salto elástico e cor primária do tema.
 * - FAILED: ícone de alerta em cor de erro.
 */
@Composable
fun MessageDeliveryStatusBadge(
    deliveryStatus: String,
    messageId: String,
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    val neutralTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
    val readTint = MaterialTheme.colorScheme.primary
    val errorTint = MaterialTheme.colorScheme.error

    AnimatedContent(
        targetState = deliveryStatus,
        transitionSpec = {
            (fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.75f, animationSpec = tween(220)))
                .togetherWith(fadeOut(animationSpec = tween(150)) + scaleOut(targetScale = 0.75f, animationSpec = tween(150)))
        },
        label = "msg_status_transition",
        modifier = modifier.testTag("chat_delivery_status_$messageId"),
    ) { status ->
        when (status) {
            MessageDeliveryStatus.SENDING -> {
                SendingWaveDots(
                    isOnline = isOnline,
                    dotColor = MaterialTheme.colorScheme.primary.copy(alpha = if (isOnline) 0.9f else 0.5f),
                    description = if (isOnline) tr("A enviar") else tr("A aguardar rede"),
                )
            }
            MessageDeliveryStatus.FAILED -> {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = tr("Falha no envio"),
                    tint = errorTint,
                    modifier = Modifier.size(14.dp),
                )
            }
            MessageDeliveryStatus.READ -> {
                val popScale = remember(messageId) { Animatable(0.82f) }
                LaunchedEffect(status) {
                    popScale.snapTo(0.82f)
                    popScale.animateTo(
                        targetValue = 1.24f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                    )
                    popScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.DoneAll,
                    contentDescription = tr("Lida"),
                    tint = readTint,
                    modifier = Modifier
                        .size(15.dp)
                        .scale(popScale.value),
                )
            }
            MessageDeliveryStatus.DELIVERED -> {
                Icon(
                    imageVector = Icons.Outlined.DoneAll,
                    contentDescription = tr("Entregue"),
                    tint = neutralTint,
                    modifier = Modifier.size(15.dp),
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = tr("Enviada"),
                    tint = neutralTint,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SendingWaveDots(
    isOnline: Boolean,
    dotColor: Color,
    description: String,
) {
    val transition = rememberInfiniteTransition(label = "sending_wave_dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 960, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(14.dp)
            .semantics { contentDescription = description },
    ) {
        for (index in 0 until 3) {
            val dotProgress = if (isOnline) {
                val shifted = ((phase - index * 0.22f) % 1f + 1f) % 1f
                // Curva em sino suave entre 0f e 0.55f do ciclo
                if (shifted < 0.55f) {
                    kotlin.math.sin((shifted / 0.55f) * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
                } else {
                    0f
                }
            } else {
                0f
            }
            val yOffsetDp = if (isOnline) (-2.2f * dotProgress).dp else 0.dp
            val dotAlpha = if (isOnline) 0.4f + 0.6f * dotProgress else 0.55f

            Box(
                modifier = Modifier
                    .offset(y = yOffsetDp)
                    .size(4.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
    }
}

/**
 * Micro-barra linear (2.dp) na base da bolha enquanto a mensagem está a ser enviada.
 */
@Composable
fun MessageSendingLinearTrack(
    visible: Boolean,
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(180)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(220)),
        modifier = modifier,
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val offlineTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        val transition = rememberInfiniteTransition(label = "sending_linear_track")
        val sweep by transition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "track_sweep",
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp),
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            if (isOnline) {
                drawRect(
                    color = primaryColor.copy(alpha = 0.16f),
                    size = Size(w, h),
                )
                val barWidth = w * 0.38f
                val startX = sweep * w
                val brush = Brush.horizontalGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.05f),
                        primaryColor.copy(alpha = 0.92f),
                        primaryColor.copy(alpha = 0.05f),
                    ),
                    startX = startX,
                    endX = startX + barWidth,
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(startX, 0f),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(h / 2f, h / 2f),
                )
            } else {
                // Linha tracejada subtil quando aguarda ligação à rede
                val dashPx = 6.dp.toPx()
                val gapPx = 4.dp.toPx()
                var x = 0f
                while (x < w) {
                    val segW = minOf(dashPx, w - x)
                    drawRect(
                        color = offlineTrackColor,
                        topLeft = Offset(x, 0f),
                        size = Size(segW, h),
                    )
                    x += dashPx + gapPx
                }
            }
        }
    }
}
