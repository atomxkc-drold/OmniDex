package com.omnidex.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.R
import com.omnidex.app.ui.theme.FavoriteGold
import com.omnidex.app.ui.theme.OmniDexTheme

/**
 * App mark and wordmark: the key icon followed by {OmniDEX}, with DEX in gold.
 */
@Composable
fun OmniDexWordmark(
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.accent),
            contentAlignment = Alignment.Center
        ) {
            // Real launcher icon; the bundled foreground is only a fallback
            // if the package manager cannot resolve it.
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp)
            )
            AppIcon(
                packageName = androidx.compose.ui.platform.LocalContext.current.packageName,
                size = 40.dp
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "{",
                    color = colors.textSecondary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    "Omni",
                    color = colors.textPrimary,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    "DEX",
                    color = FavoriteGold,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp
                )
                Text(
                    "}",
                    color = colors.textSecondary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        }
    }
}
