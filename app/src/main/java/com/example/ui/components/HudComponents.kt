package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AppScreen
import com.example.ui.AssistantPhase
import com.example.ui.PendingConfirmation
import com.example.ui.theme.IrisAmber
import com.example.ui.theme.IrisBorder
import com.example.ui.theme.IrisBorderSubtle
import com.example.ui.theme.IrisCrimson
import com.example.ui.theme.IrisCyan
import com.example.ui.theme.IrisDeepSpace
import com.example.ui.theme.IrisElectricBlue
import com.example.ui.theme.IrisGlass
import com.example.ui.theme.IrisIceTeal
import com.example.ui.theme.IrisSurfaceHigh
import com.example.ui.theme.IrisTextMuted
import com.example.ui.theme.IrisTextPrimary
import com.example.ui.theme.IrisTextSecondary
import com.example.ui.theme.IrisVoid

@Composable
fun IrisBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        IrisDeepSpace,
                        IrisVoid,
                        Color(0xFF030811)
                    )
                )
            )
    ) {
        // Subtle sci-fi grid & radial atmosphere
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IrisElectricBlue.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.28f),
                    radius = size.maxDimension * 0.55f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(IrisCyan.copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.85f),
                    radius = size.maxDimension * 0.42f
                )
            )
            val step = 64f
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = IrisCyan.copy(alpha = 0.024f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = IrisCyan.copy(alpha = 0.024f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }
        content()
    }
}

@Composable
fun GlassHudCard(
    modifier: Modifier = Modifier,
    borderColor: Color = IrisBorder,
    backgroundColor: Color = IrisGlass,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) {
            Column(modifier = Modifier.padding(14.dp), content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier
        ) {
            Column(modifier = Modifier.padding(14.dp), content = content)
        }
    }
}

@Composable
fun StatusPillBadge(
    phase: AssistantPhase,
    modifier: Modifier = Modifier
) {
    val label = when (phase) {
        AssistantPhase.STANDBY -> stringResource(R.string.status_standby)
        AssistantPhase.WAKE_ARMED -> stringResource(R.string.status_wake_arming)
        AssistantPhase.LISTENING -> stringResource(R.string.status_listening)
        AssistantPhase.THINKING -> stringResource(R.string.status_thinking)
        AssistantPhase.SPEAKING -> stringResource(R.string.status_speaking)
        AssistantPhase.ERROR -> "ATTENTION"
    }

    val dotColor by animateColorAsState(
        targetValue = when (phase) {
            AssistantPhase.STANDBY -> IrisCyan
            AssistantPhase.WAKE_ARMED -> IrisCyan
            AssistantPhase.LISTENING -> IrisIceTeal
            AssistantPhase.THINKING -> IrisElectricBlue
            AssistantPhase.SPEAKING -> IrisCyan
            AssistantPhase.ERROR -> IrisCrimson
        },
        label = "status_dot_color"
    )

    val infinite = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        shape = CircleShape,
        color = dotColor.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = if (phase == AssistantPhase.STANDBY) 0.85f else pulseAlpha))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = dotColor
            )
        }
    }
}

@Composable
fun GlowingMicButton(
    phase: AssistantPhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = phase == AssistantPhase.LISTENING || phase == AssistantPhase.SPEAKING || phase == AssistantPhase.THINKING
    val accent = when (phase) {
        AssistantPhase.LISTENING -> IrisIceTeal
        AssistantPhase.SPEAKING -> IrisCyan
        AssistantPhase.THINKING -> IrisElectricBlue
        AssistantPhase.ERROR -> IrisCrimson
        else -> IrisCyan
    }

    val infinite = rememberInfiniteTransition(label = "mic_glow")
    val ringAlpha by infinite.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_ring_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(66.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        accent.copy(alpha = if (isActive) ringAlpha else 0.22f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.5.dp,
                color = accent.copy(alpha = if (isActive) 0.95f else 0.55f),
                shape = CircleShape
            )
            .background(
                if (isActive) accent.copy(alpha = 0.22f) else IrisSurfaceHigh,
                CircleShape
            )
            .clickable(onClick = onClick)
            .testTag("mic_button")
    ) {
        Icon(
            imageVector = if (isActive) Icons.Filled.Stop else Icons.Filled.Mic,
            contentDescription = stringResource(
                if (isActive) R.string.cd_stop_button else R.string.cd_mic_button
            ),
            tint = if (isActive) Color.White else accent,
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun ConfirmationModalDialog(
    confirmation: PendingConfirmation?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    if (confirmation == null) return

    val (icon, title, body) = when (confirmation) {
        is PendingConfirmation.Call -> Triple(
            Icons.Filled.Call,
            stringResource(R.string.confirm_call_title),
            "IRIS will open your Phone dialer ready to call ${confirmation.displayName} (${confirmation.phoneNumber}). You remain in full control before placing the call."
        )
        is PendingConfirmation.Sms -> Triple(
            Icons.Filled.Sms,
            stringResource(R.string.confirm_sms_title),
            "IRIS will open your Messages app for ${confirmation.phoneNumber} with:\n\n\"${confirmation.messageBody}\"\n\nReview and press Send yourself in Messages."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = IrisSurfaceHigh,
        iconContentColor = IrisAmber,
        icon = { Icon(imageVector = icon, contentDescription = null) },
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = IrisTextPrimary
            )
        },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = IrisTextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = IrisAmber,
                    contentColor = IrisVoid
                ),
                modifier = Modifier.testTag("confirm_sensitive_action_button")
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_sensitive_action_button")
            ) {
                Text(stringResource(R.string.action_cancel), color = IrisTextSecondary)
            }
        }
    )
}

private data class NavDestination(
    val screen: AppScreen,
    val labelRes: Int,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(AppScreen.CORE, R.string.nav_core, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_core"),
    NavDestination(AppScreen.CHAT, R.string.nav_chat, Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
    NavDestination(AppScreen.HUB, R.string.nav_hub, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_hub"),
    NavDestination(AppScreen.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

@Composable
fun IrisBottomNav(
    currentScreen: AppScreen,
    onSelect: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xE6061120),
        border = BorderStroke(1.dp, IrisBorderSubtle),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            navDestinations.forEach { dest ->
                val selected = currentScreen == dest.screen
                val tint = if (selected) IrisCyan else IrisTextMuted
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) IrisCyan.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onSelect(dest.screen) }
                        .testTag(dest.testTag)
                ) {
                    Icon(
                        imageVector = if (selected) dest.activeIcon else dest.inactiveIcon,
                        contentDescription = stringResource(dest.labelRes),
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(dest.labelRes).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
