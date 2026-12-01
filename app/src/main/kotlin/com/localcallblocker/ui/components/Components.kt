package com.localcallblocker.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.localcallblocker.core.model.Action
import com.localcallblocker.ui.theme.CounterTextStyle
import com.localcallblocker.ui.theme.Danger
import com.localcallblocker.ui.theme.Primary
import com.localcallblocker.ui.theme.Success
import com.localcallblocker.ui.theme.Warning

/** A titled surface card, the base container across screens. */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(16.dp)) {
            if (title != null) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
            }
            content()
        }
    }
}

/** A big counter with a caption, tabular figures for alignment. */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, accent: Color = Primary) {
    Column(modifier) {
        Text(value, style = CounterTextStyle, color = accent)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Color for a verdict/action. */
fun Action.color(): Color = when (this) {
    Action.ALLOW -> Success
    Action.SILENCE -> Warning
    Action.REJECT -> Danger
}

fun Action.label(): String = when (this) {
    Action.ALLOW -> "Autorisé"
    Action.SILENCE -> "Silencieux"
    Action.REJECT -> "Rejeté"
}

@Composable
fun VerdictChip(action: Action, modifier: Modifier = Modifier) {
    val c = action.color()
    Box(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .background(c.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .semantics { contentDescription = "Verdict : ${action.label()}" },
    ) {
        Text(action.label(), style = MaterialTheme.typography.labelMedium, color = c, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * "Protection active" indicator with a slow red pulsing halo when healthy, or a
 * muted dot when off.
 */
@Composable
fun ProtectionIndicator(active: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val haloAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
        label = "halo",
    )
    val haloRadius by transition.animateFloat(
        initialValue = 10f,
        targetValue = 26f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
        label = "radius",
    )
    val dotColor = if (active) Primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Box(
            Modifier
                .size(24.dp)
                .drawBehind {
                    if (active) {
                        drawCircle(Primary.copy(alpha = haloAlpha), radius = haloRadius, center = center)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(dotColor))
        }
        Spacer(Modifier.size(8.dp))
        Text(
            if (active) "Protection active" else "Protection inactive",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Horizontal bar row (used for top-rules and simple distributions). */
@Composable
fun LabeledBar(label: String, value: Int, max: Int, modifier: Modifier = Modifier) {
    val fraction = if (max <= 0) 0f else value.toFloat() / max
    Column(modifier.padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text("$value", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Primary),
            )
        }
    }
}
