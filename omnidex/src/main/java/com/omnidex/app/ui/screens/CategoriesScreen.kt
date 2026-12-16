package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.EntryCategories
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.ChipRow
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.ScreenHeader
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape
import com.omnidex.app.ui.motion.tactileClickable

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CategoriesScreen(
    entries: List<VaultEntry>,
    onOpenCategory: (String) -> Unit,
    onOpenProvider: (String) -> Unit,
    bottomBar: @Composable () -> Unit,
    onSearchProviders: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val colors = OmniDexTheme.colors
    val byCategory = entries.groupBy { it.category.ifBlank { EntryCategories.OTHER } }

    AppBackground(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                modifier = Modifier.fillMaxSize().statusBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ScreenHeader(
                        title = "Categories",
                        subtitle = "${entries.size} items · ${BrandCatalog.categories.size} groups",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoundIconButton(
                                    icon = Icons.Rounded.Search,
                                    contentDescription = "Search providers",
                                    onClick = onSearchProviders,
                                    tint = colors.accent
                                )
                                RoundIconButton(
                                    icon = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    onClick = onOpenSettings,
                                    tint = colors.textSecondary
                                )
                            }
                        }
                    )
                    Spacer(Modifier.height(6.dp))
                }
                item {
                    // Swipeable shortcut row: tap a group to jump into the vault.
                    ChipRow(
                        options = listOf("All") + EntryCategories.ALL,
                        selected = "",
                        label = { it },
                        onSelect = { if (it != "All") onOpenCategory(it) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                }
                itemsIndexed(EntryCategories.ALL) { index, category ->
                    val count = byCategory[category]?.size ?: 0
                    CategoryCard(
                        category = category,
                        count = count,
                        total = entries.size,
                        entries = byCategory[category].orEmpty(),
                        onClick = { onOpenCategory(category) },
                        modifier = Modifier.animateItemPlacement()
                    )
                }
                item {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "Providers",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                    )
                }
                items(BrandCatalog.credentialBrands) { brand ->
                    val brandCount = entries.count { it.brandId == brand.id }
                    BrandRow(
                        name = brand.name,
                        brandId = brand.id,
                        detail = if (brandCount == 0) brand.category else "$brandCount ${if (brandCount == 1) "entry" else "entries"}",
                        onClick = { onOpenProvider(brand.name) }
                    )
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
private fun CategoryCard(
    category: String,
    count: Int,
    total: Int,
    entries: List<VaultEntry>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .tactileClickable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = categoryIcon(category),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                com.omnidex.app.ui.motion.AnimatedCount(
                    value = count,
                    style = androidx.compose.ui.text.TextStyle(
                        color = if (count > 0) colors.accent else colors.textTertiary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Text(
                if (count == 0) "Empty" else "$count ${if (count == 1) "entry" else "entries"}",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
            Spacer(Modifier.height(6.dp))
            com.omnidex.app.ui.motion.CapsuleGauge(
                fraction = if (total > 0) count.toFloat() / total.toFloat() else 0f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
            )
        }
        if (entries.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                entries.map { it.brandId }.distinct().take(3).forEach { id ->
                    BrandTile(brandId = id, label = category, size = 24.dp)
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        Icon(
            Icons.Rounded.ArrowForward,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun BrandRow(name: String, brandId: String, detail: String, onClick: () -> Unit) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .tactileClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandTile(brandId = brandId, label = name, size = 36.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = colors.textPrimary, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = colors.textSecondary, fontSize = 11.sp)
        }
        Icon(
            Icons.Rounded.ArrowForward,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(15.dp)
        )
    }
}

private fun categoryIcon(category: String): ImageVector = when (category) {
    EntryCategories.AI -> Icons.Rounded.Memory
    EntryCategories.CLOUD -> Icons.Rounded.Cloud
    EntryCategories.DEV -> Icons.Rounded.Code
    EntryCategories.PAYMENTS -> Icons.Rounded.CreditCard
    EntryCategories.COMMS -> Icons.Rounded.Forum
    EntryCategories.DATA -> Icons.Rounded.Storage
    EntryCategories.DESIGN -> Icons.Rounded.Brush
    else -> Icons.Rounded.Widgets
}
