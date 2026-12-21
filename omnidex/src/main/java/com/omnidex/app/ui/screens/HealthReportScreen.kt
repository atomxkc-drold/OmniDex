package com.omnidex.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.data.AppSettings
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.ExpressiveSegmented
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.motion.AnimatedCount
import com.omnidex.app.ui.motion.AnimatedProgressRing
import com.omnidex.app.ui.motion.StaggeredAppear
import com.omnidex.app.ui.motion.motionMs
import com.omnidex.app.ui.motion.rotatingAngle
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private enum class HealthFilter(val label: String) {
    ALL("All"),
    CRITICAL("Critical"),
    WARNING("Warnings"),
    INFO("Info")
}

@Composable
fun HealthReportScreen(
    entries: List<VaultEntry>,
    onBack: () -> Unit,
    onEntryClick: (VaultEntry) -> Unit,
    settings: AppSettings = AppSettings(),
    onScanNow: () -> Unit = {},
    onDismiss: (Long, String) -> Unit = { _, _ -> }
) {
    val colors = OmniDexTheme.colors
    val dismissed = settings.dismissedLintFlags
    // Aggregation only reruns when the vault or the dismissal set actually changes.
    val allFlags = remember(entries, dismissed) {
        entries
            .flatMap { entry ->
                entry.lintFlags
                    .filter { flag -> "${entry.id}:${flag.ruleId}" !in dismissed }
                    .map { flag -> entry to flag }
            }
            .sortedBy { (_, flag) ->
                when (flag.severity) {
                    Severity.CRITICAL -> 0
                    Severity.WARNING -> 1
                    Severity.INFO -> 2
                }
            }
    }
    var filter by remember { mutableStateOf(HealthFilter.ALL) }
    val visibleFlags = remember(allFlags, filter) {
        allFlags.filter { (_, flag) ->
            when (filter) {
                HealthFilter.ALL -> true
                HealthFilter.CRITICAL -> flag.severity == Severity.CRITICAL
                HealthFilter.WARNING -> flag.severity == Severity.WARNING
                HealthFilter.INFO -> flag.severity == Severity.INFO
            }
        }
    }
    val lastRun = remember(settings.lastLintRunAt) {
        if (settings.lastLintRunAt > 0) {
            SimpleDateFormat("d MMM · HH:mm", Locale.getDefault()).format(Date(settings.lastLintRunAt))
        } else {
            "never"
        }
    }
    val critical = remember(allFlags) { allFlags.count { it.second.severity == Severity.CRITICAL } }
    val warning = remember(allFlags) { allFlags.count { it.second.severity == Severity.WARNING } }
    val info = remember(allFlags) { allFlags.count { it.second.severity == Severity.INFO } }
    val affected = remember(allFlags) { allFlags.map { it.first.id }.distinct().size }
    val score = (100 - (critical * 14 + warning * 6 + info * 2)).coerceIn(0, 100)
    val scoreColor = when {
        score >= 85 -> colors.accent
        score >= 60 -> colors.warning
        else -> colors.error
    }
    var scanning by remember { mutableStateOf(false) }
    LaunchedEffect(scanning) {
        if (scanning) {
            delay(700L)
            onScanNow()
            scanning = false
        }
    }
    val spin by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (scanning) 360f else 0f,
        animationSpec = tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "scan-spin"
    )

    AppBackground(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Credential health",
                            color = colors.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (scanning) "Scanning ${entries.size} credentials…" else "Last scan $lastRun",
                            color = if (scanning) colors.accent else colors.textSecondary,
                            fontSize = 11.sp
                        )                    }
                    RoundIconButton(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = "Scan now",
                        onClick = { if (!scanning) scanning = true },
                        tint = colors.accent,
                        background = colors.accentSoft,
                        modifier = Modifier.rotate(spin)
                    )
                }
            }
            item {
                StaggeredAppear(index = 0) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedProgressRing(
                                progress = score / 100f,
                                size = 98.dp,
                                stroke = 10.dp,
                                color = scoreColor
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AnimatedCount(
                                        value = score,
                                        style = androidx.compose.ui.text.TextStyle(
                                            color = colors.textPrimary,
                                            fontSize = 27.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text("score", color = colors.textSecondary, fontSize = 10.sp)
                                }
                            }
                            Spacer(Modifier.width(18.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    when {
                                        allFlags.isEmpty() -> "Everything looks healthy"
                                        score >= 85 -> "A few small tidy-ups"
                                        score >= 60 -> "Rotation is due soon"
                                        else -> "Act on these soon"
                                    },
                                    color = colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    if (allFlags.isEmpty()) {
                                        "No findings across ${entries.size} credentials."
                                    } else {
                                        "$affected of ${entries.size} credentials need attention."
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SeverityChip("$critical critical", colors.error)
                                    SeverityChip("$warning warn", colors.warning)
                                    SeverityChip("$info info", colors.accent)
                                }
                            }
                        }
                    }
                }
            }
            item {
                ExpressiveSegmented(
                    options = HealthFilter.entries.toList(),
                    selected = filter,
                    label = { it.label },
                    onSelect = { filter = it }
                )
            }
            if (!settings.credentialLintEnabled) {
                item {
                    Text(
                        "Credential linting is turned off in Settings → Intelligence.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            if (visibleFlags.isEmpty()) {
                item {
                    StaggeredAppear(index = 1) {
                        GlassSurface(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    if (allFlags.isEmpty()) "No health issues found" else "Nothing in this filter",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "Tap scan after rotating a credential, and add expiry dates so rotation checks can run.",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                                TextButton(onClick = { if (!scanning) scanning = true }) {
                                    Text(if (scanning) "Scanning…" else "Scan now", color = colors.accent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
            itemsIndexed(visibleFlags, key = { index, (entry, flag) -> "${entry.id}:${flag.ruleId}:$index" }) { index, (entry, flag) ->
                StaggeredAppear(index = index + 1) {
                    val tint = when (flag.severity) {
                        Severity.CRITICAL -> colors.error
                        Severity.WARNING -> colors.warning
                        Severity.INFO -> colors.accent
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(rowShape(OmniDexTheme.settings.cornerScale))
                            .background(colors.row)
                            .tactileClickable(pressedScale = 0.985f) { onEntryClick(entry) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = entry.title.ifBlank { "Untitled" },
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TagPill(flag.severity.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                        Text(flag.message, color = colors.textSecondary, fontSize = 12.sp)
                        flag.remediation?.let { rem ->
                            Text("Fix: $rem", color = colors.textTertiary, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onDismiss(entry.id, flag.ruleId) }) {
                                Text("Dismiss", color = colors.textSecondary, fontSize = 11.sp)
                            }
                            TextButton(onClick = { onEntryClick(entry) }) {
                                Text("Open", color = colors.accent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeverityChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, color = color, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}

/** Small helper so the spin is applied after the size modifier. */
