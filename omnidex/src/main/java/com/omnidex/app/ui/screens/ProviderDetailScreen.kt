package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.EmptyState
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.SettingsRow
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.motion.StaggeredAppear
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.VerifiedGreen

/** Explains a provider, what credential it issues and where to get it. */
@Composable
fun ProviderDetailScreen(
    brandId: String,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onAdd: () -> Unit
) {
    val colors = OmniDexTheme.colors
    val brand = BrandCatalog.by(brandId)
    AppBackground(Modifier.fillMaxSize()) {
        if (brand == null) {
            Column(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(20.dp)
            ) {
                RoundIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
                EmptyState(
                    icon = Icons.Rounded.Security,
                    title = "Provider not found",
                    text = "This provider may have been removed from the catalog."
                )
            }
            return@AppBackground
        }
        val guide = ProviderGuides.guideFor(brand)
        val types = ServiceProfiles.typesFor(brand.id, brand.category)
        val variants = ServiceProfiles.of(brand.id, brand.category).variants
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Provider",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            item {
                StaggeredAppear(index = 0) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                BrandTile(brand.id, brand.name, size = 62.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        brand.name,
                                        color = colors.textPrimary,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(brand.category, color = colors.textSecondary, fontSize = 12.sp)
                                    if (brand.keywords.isNotBlank()) {
                                        Text(
                                            brand.keywords,
                                            color = colors.textTertiary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                            Text(guide.summary, color = colors.textSecondary, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
            }
            item {
                StaggeredAppear(index = 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "What you can store",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            types.forEach { type -> TagPill(type.label, color = colors.accentSoft) }
                        }
                        if (variants.isNotEmpty()) {
                            Text(
                                "Common flavours: ${variants.joinToString(", ")}",
                                color = colors.textTertiary,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
            item {
                StaggeredAppear(index = 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "How to get it",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        guide.steps.forEachIndexed { index, step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(com.omnidex.app.ui.theme.rowShape(OmniDexTheme.settings.cornerScale))
                                    .background(colors.row)
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${index + 1}",
                                        color = colors.accent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(step, color = colors.textPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
            }
            guide.note?.let { note ->
                item {
                    StaggeredAppear(index = 3) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(com.omnidex.app.ui.theme.rowShape(OmniDexTheme.settings.cornerScale))
                                .background(colors.warning.copy(alpha = 0.10f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(note, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
            item {
                StaggeredAppear(index = 4) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Official links",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                        SettingsRow(
                            title = "Get a credential",
                            supporting = brand.consoleUrl,
                            leading = { Icon(Icons.Rounded.Link, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                Icon(
                                    Icons.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = { onOpenUrl(brand.consoleUrl) }
                        )
                        if (brand.docsUrl.isNotBlank()) {
                            SettingsRow(
                                title = "Documentation",
                                supporting = brand.docsUrl,
                                leading = { Icon(Icons.Rounded.Code, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                                trailing = {
                                    Icon(
                                        Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = { onOpenUrl(brand.docsUrl) }
                            )
                        }
                    }
                }
            }
            item {
                StaggeredAppear(index = 5) {
                    PrimaryButton(
                        label = "Add a ${brand.name} entry",
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 6.dp)) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = VerifiedGreen,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "You can verify the credential before it is saved.",
                        color = colors.textTertiary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
