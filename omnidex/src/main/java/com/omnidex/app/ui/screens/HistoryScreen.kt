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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.HistoryAction
import com.omnidex.app.domain.HistoryPoint
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.theme.OmniDexTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    entry: VaultEntry?,
    onBack: () -> Unit,
    onRollback: (HistoryPoint) -> Unit
) {
    val colors = OmniDexTheme.colors
    val dateFormat = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.getDefault())
    var pending by remember { mutableStateOf<HistoryPoint?>(null) }

    AppBackground(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RoundIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                onClick = onBack
            )
            Text(
                text = "Credential history",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = entry?.title ?: "Unknown entry",
            color = colors.textSecondary,
            fontSize = 13.sp
        )

        if (entry == null) {
            Text("This entry no longer exists.", color = colors.textSecondary, fontSize = 14.sp)
            return@Column
        }

        Text(
            "Snapshots are encrypted with the same master key. Restoring replaces the current value and keeps another snapshot so the change can be undone.",
            color = colors.textSecondary,
            fontSize = 12.sp
        )

        if (entry.history.isEmpty()) {
            Spacer(Modifier.height(18.dp))
            GlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.History, null, tint = colors.textSecondary, modifier = Modifier.height(28.dp))
                    Text("No saved versions yet", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    Text(
                        "A snapshot is written whenever the secret or its extra fields change.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            return@Column
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(entry.history) { index, point ->
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFormat.format(Date(point.timestamp)),
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            TagPill(
                                when (point.action) {
                                    HistoryAction.CREATE -> "Created"
                                    HistoryAction.ROLLBACK -> "Rollback"
                                    HistoryAction.UPDATE -> "Update"
                                }
                            )
                        }
                        Text(
                            when {
                                index == 0 -> "Newest snapshot"
                                index == entry.history.lastIndex -> "Oldest snapshot"
                                else -> "Version ${entry.history.size - index}"
                            },
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                        point.label?.takeIf { it.isNotBlank() }?.let {
                            Text(it, color = colors.accent, fontSize = 11.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { pending = point }) {
                                Icon(
                                    Icons.Rounded.Restore,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.height(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Restore", color = colors.accent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
    }

    pending?.let { point ->
        val changes = mutableListOf<String>()
        if (entry != null && point.secretBlob != entry.secret) changes.add("secret value")
        if (entry != null && point.extrasBlob != entry.extrasBlob) changes.add("provider fields")
        if (changes.isEmpty()) changes.add("metadata only")
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Restore this version?") },
            text = {
                Text(
                    "This snapshot from " + dateFormat.format(Date(point.timestamp)) +
                        " restores: ${changes.joinToString()}. The current value is snapshotted first, " +
                        "so the change can be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    onRollback(point)
                }) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }
}
