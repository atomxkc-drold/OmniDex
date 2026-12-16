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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SearchOff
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.EntryCategories
import com.omnidex.app.ui.brand.Brand
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.ChipRow
import com.omnidex.app.ui.components.EmptyState
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.SearchPill
import com.omnidex.app.ui.motion.StaggeredAppear
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape

/** Searchable provider directory; picks a brand for a new entry. */
@Composable
fun ProviderSearchScreen(
    onBack: () -> Unit,
    onPickBrand: (String?) -> Unit
) {
    val colors = OmniDexTheme.colors
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    val all = remember { BrandCatalog.ALL.sortedBy { it.name } }
    val brands = all.filter { brand ->
        (category == "All" || brand.category == category) &&
            (query.isBlank() ||
                brand.name.contains(query, true) ||
                brand.category.contains(query, true) ||
                brand.keywords.contains(query, true))
    }
    AppBackground(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Providers",
                            color = colors.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${all.size} services · tap one to start an entry",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
            item {
                SearchPill(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Search providers, categories or keywords"
                )
            }
            item {
                ChipRow(
                    options = listOf("All") + EntryCategories.ALL,
                    selected = category,
                    label = { if (it == "All") "All" else it.substringBefore(' ') },
                    onSelect = { category = it }
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape(OmniDexTheme.settings.cornerScale))
                        .background(colors.row)
                        .tactileClickable(pressedScale = 0.985f) { onPickBrand(null) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BrandTile("", "None", size = 34.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("No provider", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("A free-form entry with provider details hidden", color = colors.textSecondary, fontSize = 11.sp)
                    }
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            }
            if (brands.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "No provider matches",
                        text = "Try a shorter search or another category."
                    )
                }
            } else {
                items(brands, key = { it.id }) { brand ->
                    StaggeredAppear(key = brand.id) {
                        ProviderRow(brand, onPick = { onPickBrand(brand.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderRow(brand: Brand, onPick: () -> Unit) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .tactileClickable(pressedScale = 0.985f, onClick = onPick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandTile(brand.id, brand.name, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                brand.name,
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(brand.category, color = colors.textSecondary, fontSize = 11.sp)
            if (brand.keywords.isNotBlank()) {
                Text(
                    brand.keywords,
                    color = colors.textTertiary,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.ChevronRight, contentDescription = "Open ${brand.name}", tint = colors.accent, modifier = Modifier.size(18.dp))
        }
    }
}
