package com.omnidex.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.CheckStatus
import com.omnidex.app.domain.VerificationReport
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.security.CredentialVerifier
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.components.SecondaryButton
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.VerifiedGreen
import kotlinx.coroutines.launch

private enum class Stage { CHOICE, RUNNING, RESULT }

/**
 * Pre-save gate: verify the entry (format + optional provider connection),
 * save unverified, or override a failed check. Nothing is persisted until the
 * caller's onSave runs.
 */
@Composable
fun VerifySaveDialog(
    entry: VaultEntry,
    secret: String,
    extras: Map<String, String>,
    onlineChecksEnabled: Boolean,
    onVerify: suspend (VaultEntry, String, Map<String, String>) -> VerificationReport,
    onSave: (VerificationStatus, String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = OmniDexTheme.colors
    val scope = rememberCoroutineScope()
    val liveAvailable = remember(entry, extras) { CredentialVerifier.liveSupported(entry, extras) }
    var stage by remember { mutableStateOf(Stage.CHOICE) }
    var report by remember { mutableStateOf<VerificationReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    fun runVerification() {
        stage = Stage.RUNNING
        error = null
        scope.launch {
            runCatching { onVerify(entry, secret, extras) }
                .onSuccess {
                    report = it
                    stage = Stage.RESULT
                }
                .onFailure {
                    error = it.message ?: "Verification failed"
                    stage = Stage.RESULT
                }
        }
    }
    AlertDialog(
        onDismissRequest = { if (stage != Stage.RUNNING) onDismiss() },
        title = {
            Text(
                when (stage) {
                    Stage.CHOICE -> "Save this entry?"
                    Stage.RUNNING -> "Checking…"
                    Stage.RESULT -> "Verification result"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (stage) {
                    Stage.CHOICE -> {
                        Text(
                            "Format and provider details are checked on the device. For supported services OmniDex can also ask the provider whether the credential works.",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (onlineChecksEnabled) Icons.Rounded.Security else Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (onlineChecksEnabled && liveAvailable) VerifiedGreen else colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                when {
                                    !onlineChecksEnabled -> "Online checks are off in Settings → Security"
                                    liveAvailable -> "Provider connection test is available"
                                    else -> "This provider has no live test yet; local checks only"
                                },
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        PrimaryButton(
                            label = "Verify & save",
                            onClick = { runVerification() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        SecondaryButton(
                            label = "Save without verifying",
                            onClick = { onSave(VerificationStatus.UNVERIFIED, "Saved without verification") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Stage.RUNNING -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = colors.accent,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                "Checking format and provider…",
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            "Only the credential's own provider is contacted, over HTTPS. Nothing is logged.",
                            color = colors.textTertiary,
                            fontSize = 10.sp
                        )
                    }
                    Stage.RESULT -> {
                        val current = report
                        if (current == null) {
                            Text(error ?: "Could not run the checks.", color = colors.error, fontSize = 12.sp)
                        } else {
                            ResultHeader(current)
                            current.checks.forEach { check ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                        .background(colors.rowInset)
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = when (check.status) {
                                            CheckStatus.PASS -> Icons.Rounded.CheckCircle
                                            CheckStatus.FAIL -> Icons.Rounded.ErrorOutline
                                            CheckStatus.INFO -> Icons.Rounded.Info
                                            CheckStatus.SKIPPED -> Icons.Rounded.Warning
                                        },
                                        contentDescription = null,
                                        tint = when (check.status) {
                                            CheckStatus.PASS -> VerifiedGreen
                                            CheckStatus.FAIL -> colors.error
                                            CheckStatus.SKIPPED -> colors.warning
                                            CheckStatus.INFO -> colors.accent
                                        },
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            check.label,
                                            color = colors.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (check.detail.isNotBlank()) {
                                            Text(check.detail, color = colors.textSecondary, fontSize = 10.sp)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            when (current.status) {
                                VerificationStatus.VERIFIED -> {
                                    PrimaryButton(
                                        label = "Save verified entry",
                                        onClick = { onSave(current.status, current.summary) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                VerificationStatus.FAILED, VerificationStatus.PARTIAL -> {
                                    PrimaryButton(
                                        label = "Override & save",
                                        onClick = {
                                            val note = current.failedChecks.firstOrNull()?.detail
                                                ?: current.summary.ifBlank { "Could not fully verify" }
                                            onSave(VerificationStatus.OVERRIDDEN, note)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    SecondaryButton(
                                        label = "Check again",
                                        onClick = { runVerification() },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        "Override marks the entry amber, never green. You can re-check it from the entry later.",
                                        color = colors.textTertiary,
                                        fontSize = 10.sp
                                    )
                                }
                                else -> {
                                    PrimaryButton(
                                        label = "Save",
                                        onClick = { onSave(current.status, current.summary) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (stage != Stage.RUNNING) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
        containerColor = colors.rowStrong
    )
}

@Composable
private fun ResultHeader(report: VerificationReport) {
    val colors = OmniDexTheme.colors
    val (tint, icon) = when (report.status) {
        VerificationStatus.VERIFIED -> VerifiedGreen to Icons.Rounded.CheckCircle
        VerificationStatus.FAILED -> colors.error to Icons.Rounded.ErrorOutline
        VerificationStatus.PARTIAL -> colors.warning to Icons.Rounded.Warning
        else -> colors.textSecondary to Icons.Rounded.Info
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                when (report.status) {
                    VerificationStatus.VERIFIED -> "All applicable checks passed"
                    VerificationStatus.FAILED -> "Something didn't match"
                    VerificationStatus.PARTIAL -> "Partially verified"
                    else -> report.status.label
                },
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                if (report.liveAttempted) "Format + live provider check" else "Format and metadata only",
                color = colors.textSecondary,
                fontSize = 10.sp
            )
        }
    }
}
