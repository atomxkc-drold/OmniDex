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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.motion.CapsuleGauge
import com.omnidex.app.ui.components.EmptyState
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.ScreenHeader
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.SettingsRow
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.motion.AnimatedCount
import com.omnidex.app.ui.motion.AnimatedProgressRing
import com.omnidex.app.ui.motion.StaggeredAppear
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.VerifiedGreen
import com.omnidex.app.ui.theme.rowShape

/** Pre-computed dashboard figures so recomposition does no vault-wide work. */
private data class InsightsStats(
    val verified: Int,
    val failed: Int,
    val overridden: Int,
    val expiring: Int,
    val canaries: Int,
    val noSecret: Int,
    val linked: Int,
    val byCategory: List<Pair<String, List<VaultEntry>>>,
    val byProvider: List<Pair<String, List<VaultEntry>>>,
    val recent: List<VaultEntry>
)

/** Dashboard tab: vault health, verification, categories and recent activity. */
@Composable
fun InsightsScreen(
    entries: List<VaultEntry>,
    onOpenEntry: (Long) -> Unit,
    onOpenHealth: () -> Unit,
    onOpenMesh: () -> Unit,
    onOpenSettings: () -> Unit = {},
    bottomBar: @Composable () -> Unit
) {
    val colors = OmniDexTheme.colors
    val total = entries.size
    // One pass per vault change instead of seven aggregations per recomposition.
    val stats = remember(entries) {
        InsightsStats(
            verified = entries.count { it.verification == VerificationStatus.VERIFIED },
            failed = entries.count { it.verification == VerificationStatus.FAILED },
            overridden = entries.count {
                it.verification == VerificationStatus.OVERRIDDEN || it.verification == VerificationStatus.PARTIAL
            },
            expiring = entries.count { it.isExpired() || it.expiresSoon() },
            canaries = entries.count { it.isCanary },
            noSecret = entries.count { it.secretOptional },
            linked = entries.count { it.usedByApps.isNotEmpty() },
            byCategory = entries.groupBy { it.category.ifBlank { "Other" } }
                .toList()
                .sortedByDescending { it.second.size }
                .take(6),
            byProvider = entries.groupBy { it.brandId }
                .toList()
                .sortedByDescending { it.second.size }
                .take(5),
            recent = entries.sortedByDescending { it.updatedAt }.take(4)
        )
    }
    val verified = stats.verified
    val failed = stats.failed
    val overridden = stats.overridden
    val expiring = stats.expiring
    val canaries = stats.canaries
    val noSecret = stats.noSecret
    val byCategory = stats.byCategory
    val byProvider = stats.byProvider
    val recent = stats.recent
    val score = if (total == 0) 100 else ((verified.toFloat() / total) * 100).toInt()

    AppBackground(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxHeight()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 128.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ScreenHeader(
                        title = "Insights",
                        subtitle = if (total == 0) "Nothing to measure yet" else "$total items · $verified fully verified",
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
                if (total == 0) {
                    item {
                        EmptyState(
                            icon = Icons.Rounded.Insights,
                            title = "Your dashboard is empty",
                            text = "Add a credential and the vault starts reporting health, providers and verification."
                        )
                    }
                } else {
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
                                        size = 96.dp,
                                        stroke = 9.dp,
                                        color = when {
                                            failed > 0 -> colors.error
                                            score >= 80 -> VerifiedGreen
                                            else -> colors.warning
                                        }
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            AnimatedCount(
                                                value = score,
                                                style = androidx.compose.ui.text.TextStyle(
                                                    color = colors.textPrimary,
                                                    fontSize = 25.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            )
                                            Text("% verified", color = colors.textSecondary, fontSize = 9.sp)
                                        }
                                    }
                                    Spacer(Modifier.width(16.dp))
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            if (failed > 0) "$failed check(s) need attention"
                                            else if (score >= 80) "Vault in good shape"
                                            else "Verify more entries",
                                            color = colors.textPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TagPill("$verified verified", color = VerifiedGreen.copy(alpha = 0.16f))
                                            if (overridden > 0) TagPill("$overridden manual", color = colors.warning.copy(alpha = 0.16f))
                                            if (failed > 0) TagPill("$failed failed", color = colors.error.copy(alpha = 0.16f))
                                        }
                                        Text(
                                            "$expiring expiring · $canaries canaries · $noSecret without secrets",
                                            color = colors.textSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickCard(
                                modifier = Modifier.weight(1f),
                                title = "Health",
                                value = "$expiring",
                                supporting = "expiring or expired",
                                icon = Icons.Rounded.Schedule,
                                onClick = onOpenHealth
                            )
                            QuickCard(
                                modifier = Modifier.weight(1f),
                                title = "Mesh",
                                value = "${stats.linked}",
                                supporting = "linked credentials",
                                icon = Icons.Rounded.Security,
                                onClick = onOpenMesh
                            )
                        }
                    }
                    if (byCategory.isNotEmpty()) {
                        item {
                            StaggeredAppear(index = 2) {
                                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                                    Column(
                                        Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Text("Categories", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                        byCategory.forEach { (category, list) ->
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row {
                                                    Text(category, color = colors.textSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                                    Text("${list.size}", color = colors.textPrimary, fontSize = 11.sp)
                                                }
                                                CapsuleGauge(
                                                    fraction = list.size.toFloat() / total,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (byProvider.isNotEmpty()) {
                        item {
                            StaggeredAppear(index = 3) {
                                SettingsSectionTitle("Top providers")
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                byProvider.forEach { (brandId, list) ->
                                    val brand = BrandCatalog.by(brandId)
                                    SettingsRow(
                                        leading = {
                                            com.omnidex.app.ui.components.BrandTile(brandId, brand?.name ?: "None", size = 30.dp)
                                        },
                                        title = brand?.name ?: "No provider",
                                        supporting = "${list.size} ${if (list.size == 1) "entry" else "entries"}",
                                        trailing = {
                                            TagPill("${list.count { it.verification == VerificationStatus.VERIFIED }} verified")
                                        }
                                    )
                                }
                            }
                        }
                    }
                    item { SettingsSectionTitle("Recently updated") }
                    items(recent.size) { index ->
                        val entry = recent[index]
                        val status = entry.verification
                        SettingsRow(
                            modifier = Modifier.tactileClickable(pressedScale = 0.985f) { onOpenEntry(entry.id) },
                            leading = {
                                com.omnidex.app.ui.components.BrandTile(entry.brandId, entry.title, size = 30.dp)
                            },
                            title = entry.title.ifBlank { "Untitled" },
                            supporting = listOfNotNull(
                                BrandCatalog.by(entry.brandId)?.name ?: entry.brandLabel.ifBlank { null },
                                entry.category.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            trailing = {
                                Icon(
                                    imageVector = when (status) {
                                        VerificationStatus.VERIFIED -> Icons.Rounded.CheckCircle
                                        VerificationStatus.FAILED -> Icons.Rounded.ErrorOutline
                                        else -> Icons.Rounded.Key
                                    },
                                    contentDescription = null,
                                    tint = when (status) {
                                        VerificationStatus.VERIFIED -> VerifiedGreen
                                        VerificationStatus.FAILED -> colors.error
                                        else -> colors.textSecondary
                                    },
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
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
private fun QuickCard(
    title: String,
    value: String,
    supporting: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OmniDexTheme.colors
    Column(
        modifier = modifier
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .tactileClickable(pressedScale = 0.97f, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
        Text(value, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(title, color = colors.textSecondary, fontSize = 11.sp)
        Text(supporting, color = colors.textTertiary, fontSize = 9.sp)
    }
}

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text,
        color = OmniDexTheme.colors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}
