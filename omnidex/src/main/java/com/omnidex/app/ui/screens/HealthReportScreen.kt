package com.omnidex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.data.AppSettings
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.theme.OmniDexTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val allFlags = entries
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

    val dateFormat = SimpleDateFormat("d MMM · HH:mm", Locale.getDefault())
    val lastRun = if (settings.lastLintRunAt > 0) dateFormat.format(Date(settings.lastLintRunAt)) else "never"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Credential health",
                    color = colors.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text("Last scan $lastRun", color = colors.textSecondary, fontSize = 11.sp)
            }
            TextButton(onClick = onScanNow) {
                Text("Scan now", color = colors.accent, fontSize = 12.sp)
            }
        }

        if (!settings.credentialLintEnabled) {
            Text(
                "Credential linting is turned off in Settings → Intelligence. Turn it on to see health results.",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }

        val critical = allFlags.count { it.second.severity == Severity.CRITICAL }
        val warning = allFlags.count { it.second.severity == Severity.WARNING }
        val info = allFlags.count { it.second.severity == Severity.INFO }

        Text(
            text = "$critical Critical · $warning Warning · $info Info",
            color = colors.textSecondary,
            fontSize = 13.sp
        )

        if (allFlags.isEmpty()) {
            Spacer(Modifier.height(18.dp))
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
                        modifier = Modifier.height(30.dp)
                    )
                    Text(
                        "No health issues found",
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Tap Scan now after changing credentials, or add an expiry date so rotation checks can run.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allFlags) { (entry, flag) ->
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = when (flag.severity) {
                                    Severity.CRITICAL -> colors.error
                                    Severity.WARNING -> colors.warning
                                    Severity.INFO -> colors.accent
                                },
                                modifier = Modifier.height(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = entry.title.ifBlank { "Untitled" },
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TagPill(flag.severity.name)
                        }
                        Text(
                            text = flag.message,
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                        flag.remediation?.let { rem ->
                            Text(
                                text = "Remediation: $rem",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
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
