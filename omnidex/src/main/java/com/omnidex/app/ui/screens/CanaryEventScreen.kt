package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.omnidex.app.security.AuditLogger
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.motion.shimmerBrush
import com.omnidex.app.ui.theme.rowShape
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.theme.OmniDexTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Composable
fun CanaryEventScreen(
    onBack: () -> Unit
) {
    val colors = OmniDexTheme.colors
    val context = LocalContext.current
    var eventState by remember { mutableStateOf<List<CanaryEvent>?>(null) }
    LaunchedEffect(Unit) {
        eventState = withContext(Dispatchers.IO) {
            AuditLogger.readAll(context)
            .mapNotNull { line ->
                val parts = line.split(" | ", limit = 3)
                if (parts.size < 2 || parts[1] != "canary_trip") return@mapNotNull null
                val detail = runCatching { JSONObject(parts.getOrElse(2) { "{}" }) }.getOrNull()
                CanaryEvent(
                    timestamp = parts[0],
                    vector = detail?.optString("vector").orEmpty().ifBlank { "UNKNOWN" },
                    title = detail?.optString("title").orEmpty().ifBlank {
                        detail?.optString("entryId")?.takeIf { it.isNotBlank() && it != "0" }
                            ?.let { "Entry #$it" } ?: "Vault-wide"
                    }
                )
            }
            .reversed()
        }
    }
    val events = eventState.orEmpty()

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
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Canary events",
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = when {
                        eventState == null -> "Reading local events…"
                        events.isEmpty() -> "No trips recorded"
                        else -> "${events.size} trip(s) recorded"
                    },
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Text(
            "A trip means a fake credential was copied, exported, imported or injected. It does not leave the device.",
            color = colors.textSecondary,
            fontSize = 12.sp
        )

        if (eventState == null) {
            val brush = shimmerBrush(colors.accent)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(rowShape(OmniDexTheme.settings.cornerScale))
                            .background(brush)
                    )
                }
            }
            return@Column
        }

        if (events.isEmpty()) {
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
                    Text("No canary trips", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                    Text(
                        "Plant a canary from Settings → Security and watch this space.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            return@Column
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(events) { event ->
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.BugReport,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.height(16.dp)
                            )
                            Text(
                                text = event.title,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TagPill(event.vector, color = colors.error.copy(alpha = 0.18f))
                        }
                        Text(event.timestamp, color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
            }
        }
    }
    }
}

private data class CanaryEvent(
    val timestamp: String,
    val vector: String,
    val title: String
)
