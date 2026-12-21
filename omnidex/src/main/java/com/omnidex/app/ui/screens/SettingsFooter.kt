package com.omnidex.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.BuildConfig
import com.omnidex.app.R
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme

/**
 * App footer: build identity, the device note, project links and the vault
 * crypto note. Sits at the end of Settings, mirroring DubTonic's footer card.
 */
@Composable
internal fun SettingsFooter() {
    val colors = OmniDexTheme.colors
    val version = BuildConfig.VERSION_NAME.substringBefore("-").ifBlank { "1.0.0" }

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 32.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.footer_kc),
                    contentDescription = "Atomxkc-Droid",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "OmniDex v$version",
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Made 100% on a Samsung Galaxy S25",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Text(
                        text = "(Using AntiGem, Ollama, and Deepseek v4.1 Flash)",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    FooterLink(
                        icon = R.drawable.footer_github,
                        label = "Atomxkc-Droid",
                        url = "https://github.com/atomxkc-drold?tab=repositories"
                    )
                    Spacer(Modifier.height(5.dp))
                    FooterLink(
                        icon = R.drawable.footer_dubtonic,
                        label = "DubTonic",
                        url = "https://github.com/atomxkc-drold/DubTonic"
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "local vault · AES-256-GCM + PBKDF2",
                    color = colors.textTertiary,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    FooterServiceIcon(R.drawable.footer_antigem, "AntiGem")
                    FooterServiceIcon(R.drawable.footer_ollama, "Ollama")
                    FooterServiceIcon(R.drawable.footer_deepseek, "DeepSeek")
                }
            }
        }
    }
}

/** Underlined project link with its own small logo, opened through the system handler. */
@Composable
private fun FooterLink(icon: Int, label: String, url: String) {
    val colors = OmniDexTheme.colors
    val uriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .tactileClickable(pressedScale = 0.97f) {
                runCatching { uriHandler.openUri(url) }
            }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Image(
            painter = painterResource(icon),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        Text(
            text = label,
            color = colors.accent,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            textDecoration = TextDecoration.Underline
        )
    }
}

@Composable
private fun FooterServiceIcon(icon: Int, description: String) {
    Image(
        painter = painterResource(icon),
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(7.dp))
    )
}
