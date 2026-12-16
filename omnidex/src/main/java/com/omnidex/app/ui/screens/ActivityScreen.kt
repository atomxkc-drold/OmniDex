package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ImportExport
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.security.AuditLogger
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.ChipRow
import com.omnidex.app.ui.components.EmptyState
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.ScreenHeader
import com.omnidex.app.ui.motion.StaggeredAppear
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.VerifiedGreen
import com.omnidex.app.ui.theme.rowShape

private data class AuditRow(val time: String, val action: String, val detail: String)

/** Plain-language audit trail for everything the vault recorded locally. */
@Composable
fun ActivityScreen(
    onOpenSettings: () -> Unit = {},
    bottomBar: @Composable () -> Unit
) {
    val colors = OmniDexTheme.colors
    val context = LocalContext.current
    val all = remember {
        AuditLogger.readAll(context).mapNotNull { line ->
            val parts = line.split(" | ", limit = 3)
            if (parts.size < 2) return@mapNotNull null
            AuditRow(
                time = parts[0].removeSuffix("Z").replace("T", " · ").takeLast(17),
                action = parts[1],
                detail = parts.getOrElse(2) { "" }
            )
        }.reversed()
    }
    val filters = listOf("All", "Security", "Verification", "Changes")
    var filter by remember { mutableStateOf("All") }
    val rows = all.filter { row ->
        when (filter) {
            "Security" -> row.action.startsWith("unlock") || row.action.contains("canary") ||
                row.action.contains("policy") || row.action.contains("session") ||
                row.action.contains("root") || row.action.contains("verification_override")
            "Verification" -> row.action.startsWith("verification")
            "Changes" -> row.action.contains("entry_") || row.action.contains("import") ||
                row.action.contains("export") || row.action.contains("history") ||
                row.action.contains("token_") || row.action.contains("lint")
            else -> true
        }
    }
    AppBackground(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ScreenHeader(
                        title = "History",
                        subtitle = if (all.isEmpty()) "Nothing recorded yet" else "${all.size} local events",
                        trailing = {
                            RoundIconButton(
                                icon = Icons.Rounded.Settings,
                                contentDescription = "Settings",
                                onClick = onOpenSettings,
                                tint = colors.textSecondary
                            )
                        }
                    )
                }
                item {
                    ChipRow(
                        options = filters,
                        selected = filter,
                        label = { it },
                        onSelect = { filter = it }
                    )
                }
                if (rows.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.Security,
                            title = if (all.isEmpty()) "No activity yet" else "Nothing in this filter",
                            text = "Copies, unlocks, verification runs and vault changes appear here. The log stays on this device."
                        )
                    }
                } else {
                    itemsIndexed(rows) { index, row ->
                        StaggeredAppear(index = index.coerceAtMost(10), key = "${row.time}${row.action}") {
                            ActivityRow(row)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) { bottomBar() }
        }
    }
}

@Composable
private fun ActivityRow(row: AuditRow) {
    val colors = OmniDexTheme.colors
    val (icon, tint) = when {
        row.action.startsWith("verification") && row.action.contains("verified") -> Icons.Rounded.CheckCircle to VerifiedGreen
        row.action.startsWith("verification") -> Icons.Rounded.Security to colors.warning
        row.action == "copy" -> Icons.Rounded.ContentCopy to colors.accent
        row.action.contains("canary") -> Icons.Rounded.BugReport to colors.error
        row.action.startsWith("unlock") -> Icons.Rounded.Lock to colors.accent
        row.action.contains("session") -> Icons.Rounded.Timer to colors.accent
        row.action.contains("import") || row.action.contains("export") -> Icons.Rounded.ImportExport to colors.accent
        row.action.contains("delete") || row.action.contains("reset") -> Icons.Rounded.Delete to colors.error
        else -> Icons.Rounded.Warning to colors.textSecondary
    }
    val friendly = row.action
        .replace('_', ' ')
        .replaceFirstChar { it.uppercase() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(friendly, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (row.detail.isNotBlank()) {
                Text(
                    row.detail,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(row.time, color = colors.textTertiary, fontSize = 9.sp)
        }
    }
}
