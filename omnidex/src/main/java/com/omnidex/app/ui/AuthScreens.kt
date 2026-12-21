package com.omnidex.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Shield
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.ErrorLine
import com.omnidex.app.ui.components.ExpressiveTextField
import com.omnidex.app.ui.components.OmniDexWordmark
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.components.SecondaryButton
import com.omnidex.app.ui.motion.breathing
import com.omnidex.app.ui.motion.rotatingAngle
import com.omnidex.app.ui.motion.shake
import com.omnidex.app.ui.theme.OmniDexTheme

@Composable
private fun AuthShell(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val colors = OmniDexTheme.colors
    AppBackground(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            OmniDexWordmark(modifier = Modifier.padding(bottom = 18.dp))
            VaultGlyph()
            Spacer(Modifier.height(22.dp))
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 320.dp)
            )
            Spacer(Modifier.height(28.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) { content() }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Encrypted on device · AES-256-GCM",
                color = colors.textSecondary.copy(alpha = 0.8f),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun SetupScreen(
    onCreate: (String) -> Unit,
    error: String?,
    busy: Boolean = false
) {
    val colors = OmniDexTheme.colors
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    AuthShell(
        title = "Create your vault",
        subtitle = "One master password protects every token, key and link. It never leaves this device."
    ) {
        ExpressiveTextField(
            value = password,
            onValueChange = { password = it; localError = null },
            label = "Master password",
            placeholder = "At least 8 characters",
            isSecret = true
        )
        Spacer(Modifier.height(12.dp))
        ExpressiveTextField(
            value = confirm,
            onValueChange = { confirm = it; localError = null },
            label = "Confirm password",
            placeholder = "Repeat the password",
            isSecret = true
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.shake(localError ?: error)) {
            ErrorLine(localError ?: error)
        }
        if (password.isNotEmpty()) {
            val strength = passwordStrength(password)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Strength",
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.width(54.dp)
                )
                com.omnidex.app.ui.motion.CapsuleGauge(
                    fraction = strength,
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp),
                    color = when {
                        strength >= 0.75f -> colors.accent
                        strength >= 0.45f -> colors.warning
                        else -> colors.error
                    }
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        strength >= 0.85f -> "Strong"
                        strength >= 0.6f -> "Good"
                        strength >= 0.4f -> "Fair"
                        else -> "Weak"
                    },
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            label = if (busy) "Creating vault…" else "Create vault",
            enabled = !busy,
            onClick = {
                val problem = when {
                    password.length < 8 -> "Use at least 8 characters"
                    password != confirm -> "Passwords do not match"
                    else -> null
                }
                localError = problem
                if (problem == null) onCreate(password)
            }
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                Icons.Rounded.Shield,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Biometric unlock becomes available once the vault exists.",
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
fun UnlockScreen(
    error: String?,
    biometricAvailable: Boolean,
    biometricNotice: String? = null,
    onSubmitPassword: (String) -> Unit,
    onBiometric: () -> Unit,
    busy: Boolean = false
) {
    val colors = OmniDexTheme.colors
    var password by remember { mutableStateOf("") }
    var triedBiometric by remember { mutableStateOf(false) }

    AuthShell(
        title = "Welcome back",
        subtitle = "Unlock to reach your tokens, API keys and links."
    ) {
        ExpressiveTextField(
            value = password,
            onValueChange = { password = it },
            label = "Master password",
            placeholder = "Enter master password",
            isSecret = true
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.shake(error)) {
            ErrorLine(error)
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(
            label = if (busy) "Unlocking…" else "Unlock",
            enabled = !busy,
            onClick = { onSubmitPassword(password) }
        )
        if (biometricAvailable) {
            Spacer(Modifier.height(12.dp))
            SecondaryButton(
                label = if (triedBiometric) "Retry biometric unlock" else "Use biometrics",
                onClick = { triedBiometric = true; onBiometric() }
            )
        }
        if (biometricNotice != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = biometricNotice,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.Fingerprint,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Locks again after the auto-lock timeout",
                color = colors.textSecondary,
                fontSize = 11.sp
            )
        }
    }
}

/**
 * Animated vault mark: a slow dashed orbit around a breathing key. Pure Canvas,
 * no assets, and it stops when "Reduce visual effects" is on.
 */
@Composable
private fun VaultGlyph(size: androidx.compose.ui.unit.Dp = 96.dp) {
    val colors = OmniDexTheme.colors
    val reduce = OmniDexTheme.settings.reduceEffects
    val angle = rotatingAngle(!reduce, 14000)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .rotate(angle)
        ) {
            val stroke = 1.8.dp.toPx()
            val radius = this.size.minDimension / 2f - stroke
            drawCircle(
                color = colors.accent.copy(alpha = 0.55f),
                radius = radius,
                style = Stroke(
                    width = stroke,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 13f), 0f)
                )
            )
            drawCircle(
                color = colors.accent.copy(alpha = 0.14f),
                radius = radius * 0.86f
            )
        }
        Box(
            modifier = Modifier
                .size(size * 0.66f)
                .breathing(!reduce, amplitude = 0.045f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            colors.accent,
                            colors.accent.copy(alpha = 0.72f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Key,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

/** 0..1 heuristic used by the setup screen strength meter. */
private fun passwordStrength(value: String): Float {
    if (value.isEmpty()) return 0f
    var score = 0f
    if (value.length >= 8) score += 0.25f
    if (value.length >= 12) score += 0.2f
    if (value.length >= 16) score += 0.1f
    if (value.any { it.isUpperCase() } && value.any { it.isLowerCase() }) score += 0.2f
    if (value.any { it.isDigit() }) score += 0.12f
    if (value.any { !it.isLetterOrDigit() }) score += 0.18f
    return score.coerceIn(0f, 1f)
}
