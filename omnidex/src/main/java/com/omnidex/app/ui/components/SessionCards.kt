package com.omnidex.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.AppCatalog
import com.omnidex.app.domain.SessionToken
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.motion.AnimatedProgressRing
import com.omnidex.app.ui.motion.StaggeredAppear
import com.omnidex.app.ui.motion.rememberTicker
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape

/**
 * Live view of an ephemeral session: countdown ring, scope, entries and the
 * hand-off action. Sessions were previously invisible after creation.
 */
@Composable
fun ActiveSessionCard(
    session: SessionToken,
    entries: List<VaultEntry>,
    onInject: () -> Unit,
    onEnd: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0
) {
    val colors = OmniDexTheme.colors
    val context = LocalContext.current
    val remaining = rememberTicker(session.expiresAt)
    val total = (session.expiresAt - session.createdAt).coerceAtLeast(1L)
    val fraction = (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val minutes = (remaining / 60_000L)
    val seconds = (remaining / 1000L) % 60
    val low = fraction < 0.2f
    val ringColor = when {
        remaining <= 0L -> colors.textTertiary
        low -> colors.error
        else -> colors.accent
    }
    val sessionEntries = remember(session.entryIds, entries) {
        session.entryIds.mapNotNull { id -> entries.firstOrNull { it.id == id } }
    }
    var expiredOnce by remember(session.id) { mutableStateOf(false) }
    LaunchedEffect(remaining) {
        if (remaining <= 0L && !expiredOnce) {
            expiredOnce = true
            onEnd()
        }
    }
    StaggeredAppear(index = index, key = session.id) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(rowShape(OmniDexTheme.settings.cornerScale))
                .background(colors.row)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedProgressRing(
                    progress = if (remaining <= 0L) 1f else fraction,
                    size = 46.dp,
                    stroke = 4.dp,
                    color = ringColor,
                    track = colors.trackOff.copy(alpha = 0.28f)
                ) {
                    Text(
                        text = if (remaining <= 0L) "0" else if (minutes > 0) "$minutes" else "$seconds",
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            session.scopeLabel.uppercase(),
                            color = colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (remaining > 0L) {
                                if (minutes > 0) "${minutes}m left" else "${seconds}s left"
                            } else "expired",
                            color = if (low) colors.error else colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        sessionEntries.joinToString(" · ") { it.title }.ifBlank { "No entries" },
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                    session.targetPackage?.let { pkg ->
                        Text(
                            "Target ${AppCatalog.labelFor(context, pkg)}",
                            color = colors.textTertiary,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.rowInset)
                        .tactileClickable(pressedScale = 0.88f, onClick = onEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "End session",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .tactileClickable(pressedScale = 0.95f, onClick = onInject)
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.VpnKey,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (session.targetPackage != null) "Inject & open" else "Inject",
                        color = colors.onAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.rowInset)
                        .tactileClickable(pressedScale = 0.95f, onClick = onEnd)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("End", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (low && remaining > 0L) {
                Text(
                    "Expires in under a minute · clipboard clears after 5 seconds",
                    color = colors.error.copy(alpha = 0.85f),
                    fontSize = 10.sp
                )
            }
        }
    }
}

/** Empty state for the Sessions filter. */
@Composable
fun NoActiveSessions(onNew: () -> Unit, modifier: Modifier = Modifier) {
    val colors = OmniDexTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Rounded.Timer,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(28.dp)
        )
        Text("No live sessions", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(
            "A session hands short-lived copies of credentials to another app and expires on its own.",
            color = colors.textSecondary,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.accentSoft)
                .tactileClickable(pressedScale = 0.95f, onClick = onNew)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Start a session", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
