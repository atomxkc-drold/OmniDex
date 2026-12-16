package com.omnidex.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.ui.motion.tactileClickable
import com.omnidex.app.ui.theme.OmniDexTheme

/**
 * Undo affordance shown after a delete. The repository keeps the entry for a
 * few seconds, so a mistaken swipe no longer destroys a credential.
 */
@Composable
fun UndoBanner(
    title: String?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OmniDexTheme.colors
    AnimatedVisibility(
        visible = title != null,
        modifier = modifier,
        enter = fadeIn(tween(180)) + slideInVertically(tween(260)) { it / 2 },
        exit = fadeOut(tween(140)) + slideOutVertically(tween(180)) { it / 2 }
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            cornerRadius = 26.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = colors.error,
                    modifier = Modifier.width(16.dp)
                )
                Text(
                    text = (title ?: "Entry").let { "Deleted · $it" },
                    color = colors.textPrimary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accentSoft)
                        .tactileClickable(pressedScale = 0.94f, onClick = onUndo)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Undo,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.width(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text("Undo", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    "Dismiss",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .tactileClickable(pressedScale = 0.94f, onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }
    }
}
