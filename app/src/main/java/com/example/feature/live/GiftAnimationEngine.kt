package com.example.feature.live

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.models.RoomMessage
import com.example.ui.theme.VeloraGold
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraRose
import com.example.ui.theme.VeloraViolet
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lightweight, non-blocking 3-tier gift animation engine.
 * Never intercepts touch events or audio focus so LiveKit WebRTC voice remains uninterrupted.
 */
@Composable
fun GiftAnimationEngineOverlay(
    giftMessage: RoomMessage?,
    soundEffectsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    // Non-blocking subtle chime cue for Premium/Luxury gifts (uses STREAM_NOTIFICATION, never grabs mic focus)
    LaunchedEffect(giftMessage?.id, soundEffectsEnabled) {
        val msg = giftMessage ?: return@LaunchedEffect
        if (!soundEffectsEnabled) return@LaunchedEffect
        val tier = msg.animationTier.uppercase()
        if (tier == "BASIC") return@LaunchedEffect
        try {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 40)
            tone.startTone(
                if (tier == "LUXURY") ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_ACK,
                if (tier == "LUXURY") 220 else 130
            )
            tone.release()
        } catch (_: Exception) {
        }
    }

    val tier = giftMessage?.animationTier?.uppercase().orEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        // Tier 1: BASIC floating pill banner (top area)
        AnimatedVisibility(
            visible = giftMessage != null && tier != "PREMIUM" && tier != "LUXURY",
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 84.dp, start = 16.dp, end = 16.dp)
        ) {
            giftMessage?.let { msg ->
                GiftPillBanner(msg)
            }
        }

        // Tier 2: PREMIUM glowing aura card
        AnimatedVisibility(
            visible = giftMessage != null && tier == "PREMIUM",
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.78f),
            exit = fadeOut(tween(260)) + scaleOut(targetScale = 1.08f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            giftMessage?.let { msg ->
                PremiumGiftCard(msg)
            }
        }

        // Tier 3: LUXURY full-screen particle burst & crest overlay
        AnimatedVisibility(
            visible = giftMessage != null && tier == "LUXURY",
            enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(360)),
            modifier = Modifier.fillMaxSize()
        ) {
            giftMessage?.let { msg ->
                LuxuryGiftBurstOverlay(msg)
            }
        }
    }
}

@Composable
private fun GiftPillBanner(msg: RoomMessage) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(VeloraGold.copy(alpha = 0.94f), VeloraRose.copy(alpha = 0.92f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = VeloraObsidian, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${msg.senderName} → ${msg.recipientName.ifBlank { "Stage" }}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = VeloraObsidian,
                maxLines = 1
            )
            Text(
                text = msg.text,
                style = MaterialTheme.typography.bodySmall,
                color = VeloraObsidian.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (msg.giftQuantity > 1L) {
            Text(
                text = "×${msg.giftQuantity}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = VeloraObsidian
            )
        }
    }
}

@Composable
private fun PremiumGiftCard(msg: RoomMessage) {
    val pulse = rememberInfiniteTransition(label = "premium_pulse")
    val scale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )
    Column(
        modifier = Modifier
            .padding(horizontal = 28.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(VeloraViolet.copy(alpha = 0.92f), VeloraRose.copy(alpha = 0.90f), VeloraGold.copy(alpha = 0.92f))
                )
            )
            .border(2.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(36.dp))
        Text(
            text = "${msg.giftQuantity.coerceAtLeast(1L)}× ${msg.giftName.ifBlank { "Premium Gift" }}",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White
        )
        Text(
            text = "${msg.senderName} → ${msg.recipientName.ifBlank { "Stage" }}",
            style = MaterialTheme.typography.labelLarge,
            color = VeloraObsidian.copy(alpha = 0.9f)
        )
    }
}

@Composable
private fun LuxuryGiftBurstOverlay(msg: RoomMessage) {
    val progress = remember(msg.id) { Animatable(0f) }
    LaunchedEffect(msg.id) {
        progress.animateTo(1f, animationSpec = tween(2200, easing = LinearEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(VeloraGold.copy(alpha = 0.28f), VeloraViolet.copy(alpha = 0.22f), Color.Transparent)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.48f
            val p = progress.value
            for (i in 0 until 24) {
                val angle = (i * 15.0) * Math.PI / 180.0
                val dist = maxR * (0.25f + p * 0.75f)
                val x = center.x + (cos(angle) * dist).toFloat()
                val y = center.y + (sin(angle) * dist).toFloat()
                val alpha = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = if (i % 2 == 0) VeloraGold.copy(alpha = alpha) else VeloraRose.copy(alpha = alpha),
                    radius = (10f * (1f - p * 0.5f)).coerceAtLeast(3f),
                    center = Offset(x, y)
                )
            }
        }
        Column(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(VeloraObsidian.copy(alpha = 0.88f))
                .border(
                    2.dp,
                    Brush.horizontalGradient(listOf(VeloraGold, VeloraRose, VeloraGold)),
                    RoundedCornerShape(32.dp)
                )
                .padding(horizontal = 28.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(VeloraGold.copy(alpha = 0.45f), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(44.dp))
            }
            Text("LUXURY GIFT", style = MaterialTheme.typography.labelMedium, color = VeloraGold)
            Text(
                text = "${msg.giftQuantity.coerceAtLeast(1L)}× ${msg.giftName.ifBlank { "Royal Gift" }}",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = "${msg.senderName} → ${msg.recipientName.ifBlank { "Stage" }}",
                style = MaterialTheme.typography.titleSmall,
                color = VeloraRose
            )
        }
    }
}
