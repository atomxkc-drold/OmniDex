package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.ServiceProfiles
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.brand.ProviderGuides
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.SettingsRow
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.theme.OmniDexTheme

/** Compact "How to" guide shown from the entry editor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderGuideSheet(
    brandId: String,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val colors = OmniDexTheme.colors
    val brand = BrandCatalog.by(brandId) ?: return
    val guide = ProviderGuides.guideFor(brand)
    val types = ServiceProfiles.typesFor(brand.id, brand.category)
    val variants = ServiceProfiles.of(brand.id, brand.category).variants
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.canvas
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandTile(brand.id, brand.name, size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "How to get ${brand.name} credentials",
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(brand.category, color = colors.textSecondary, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.padding(top = 10.dp))
            Text(guide.summary, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 18.sp)
            Spacer(Modifier.padding(top = 10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                types.forEach { TagPill(it.label, color = colors.accentSoft) }
            }
            if (variants.isNotEmpty()) {
                Spacer(Modifier.padding(top = 4.dp))
                Text(
                    "Common flavours: ${variants.joinToString(", ")}",
                    color = colors.textTertiary,
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.padding(top = 12.dp))
            guide.steps.forEachIndexed { index, step ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "${index + 1}",
                            color = colors.accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(step, color = colors.textPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }
            guide.note?.let {
                Spacer(Modifier.padding(top = 8.dp))
                Text(it, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.padding(top = 12.dp))
            SettingsRow(
                title = "Get a credential",
                supporting = brand.consoleUrl,
                leading = { Icon(Icons.Rounded.Link, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                trailing = {
                    Icon(Icons.Rounded.OpenInNew, null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                },
                onClick = { onOpenUrl(brand.consoleUrl) }
            )
            if (brand.docsUrl.isNotBlank()) {
                SettingsRow(
                    title = "Documentation",
                    supporting = brand.docsUrl,
                    leading = { Icon(Icons.Rounded.Code, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    trailing = {
                        Icon(Icons.Rounded.OpenInNew, null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    },
                    onClick = { onOpenUrl(brand.docsUrl) }
                )
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
            ) {
                Text("Close", color = colors.accent)
            }
        }
    }
}
