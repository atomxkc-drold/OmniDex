package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape

@Composable
fun CompositeDetailScreen(
    entry: VaultEntry?,
    onBack: () -> Unit,
    onGenerate: () -> Unit,
    allEntries: List<VaultEntry>
) {
    val colors = OmniDexTheme.colors

    AppBackground(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
                text = "Synthetic Composer",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (entry == null) {
            Text("This composite no longer exists.", color = colors.textSecondary)
            return@Column
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Code, contentDescription = null, tint = colors.accent)
            Spacer(Modifier.width(8.dp))
            Text(
                text = entry.title.ifBlank { "Untitled composite" },
                color = colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Text(
            "Combines bound vault entries into one artifact. Values are decrypted only when you tap Generate and are copied directly to the clipboard — never written to disk.",
            color = colors.textSecondary,
            fontSize = 12.sp
        )

        Text("Template", color = colors.textSecondary, fontSize = 12.sp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(rowShape(OmniDexTheme.settings.cornerScale))
                .background(colors.row)
                .padding(14.dp)
                .horizontalScroll(rememberScrollState())
        ) {
            Text(
                text = entry.compositeTemplate.ifBlank { "No template yet. Edit this entry to add placeholders." },
                color = colors.textPrimary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Text("Bindings", color = colors.textSecondary, fontSize = 12.sp)
        if (entry.compositeBindings.isEmpty()) {
            Text(
                "No bindings yet. Use {{server.secret}} in the template and connect \"server\" to an entry.",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        } else {
            entry.compositeBindings.forEach { (name, id) ->
                val source = allEntries.firstOrNull { it.id.toString() == id }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagPill(name)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = source?.title?.ifBlank { "Entry #$id" } ?: "Missing entry #$id",
                        color = if (source == null) colors.error else colors.textPrimary,
                        fontSize = 13.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            "Placeholders: {{entry:ID:secret}} or {{binding.secret}} · fields: secret, title, account, usage, url",
            color = colors.textSecondary,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(8.dp))
        PrimaryButton(
            label = "Generate & Copy",
            onClick = onGenerate,
            modifier = Modifier.fillMaxWidth()
        )
    }
    }
}
