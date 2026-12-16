package com.omnidex.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.AiCatalog
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.ServiceProfiles
import com.omnidex.app.domain.TypeFields
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.domain.VerificationReport
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.ExpressiveTextField
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.SettingsRow
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.screens.PermissionSummary
import com.omnidex.app.ui.theme.FavoriteGold
import com.omnidex.app.ui.theme.VerifiedGreen
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.rowShape
import com.omnidex.app.ui.motion.tactileClickable
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun EntryDetailScreen(
    entry: VaultEntry,
    secretPlain: () -> String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Boolean,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onRegenerate: () -> Unit,
    onOpenUrl: (String) -> Unit,
    extras: Map<String, String> = emptyMap(),
    startRevealed: Boolean = false,
    derivedEntries: List<VaultEntry> = emptyList(),
    isComposerEnabled: Boolean = false,
    requiresBiometric: Boolean = false,
    policyDeniedReason: String? = null,
    onAuthenticate: (onSuccess: () -> Unit) -> Unit = { action -> action() },
    onOpenHistory: () -> Unit = {},
    onOpenComposite: () -> Unit = {},
    onDeriveToken: (String, String, Int, Int) -> String? = { _, _, _, _ -> null },
    onCopyDerived: (VaultEntry) -> Unit = {},
    onRevokeDerived: (VaultEntry) -> Unit = {},
    onRecheck: suspend () -> VerificationReport = {
        VerificationReport(VerificationStatus.UNVERIFIED, emptyList(), false, false, "Not checked")
    },
    onPersistVerification: (VerificationReport) -> Unit = {},
    onOverride: (String) -> Unit = {}
) {
    val colors = OmniDexTheme.colors
    val type = EntryType.from(entry.type)
    val brand = BrandCatalog.by(entry.brandId)
    var revealed by remember(entry.id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmRegenerate by remember { mutableStateOf(false) }
    var plaintext by remember(entry.id, entry.secret) { mutableStateOf("") }
    var plaintextLoaded by remember(entry.id, entry.secret) { mutableStateOf(false) }
    var showDerive by remember { mutableStateOf(false) }
    var deriveLabel by remember { mutableStateOf("") }
    var deriveScope by remember { mutableStateOf("read-only") }
    var deriveDays by remember { mutableStateOf("") }
    var deriveUses by remember { mutableStateOf("") }
    var deriveError by remember { mutableStateOf<String?>(null) }
    var rechecking by remember { mutableStateOf(false) }
    var showOverride by remember { mutableStateOf(false) }
    var overrideNote by remember { mutableStateOf("Manually approved") }
    val verifyScope = androidx.compose.runtime.rememberCoroutineScope()

    fun loadPlaintext() {
        plaintext = secretPlain()
        plaintextLoaded = true
    }

    fun requestReveal() {
        if (policyDeniedReason != null) return
        if (entry.isConsumed) return
        if (revealed) {
            revealed = false
            if (type.isSecret) {
                // Drop the decrypted value from memory as soon as it is hidden.
                plaintext = ""
                plaintextLoaded = false
            }
            return
        }
        val show = {
            if (!plaintextLoaded) loadPlaintext()
            revealed = true
        }
        if (requiresBiometric) onAuthenticate(show) else show()
    }

    if (!type.isSecret) {
        LaunchedEffect(entry.id, entry.secret) { loadPlaintext() }
    }

    var autoRevealed by remember(entry.id) { mutableStateOf(false) }
    LaunchedEffect(startRevealed, entry.id) {
        if (startRevealed && !autoRevealed) {
            autoRevealed = true
            requestReveal()
        }
    }

    AppBackground(Modifier.fillMaxSize()) {
        val entrance = remember { androidx.compose.animation.core.Animatable(0f) }
        val entranceMs = com.omnidex.app.ui.motion.motionMs(360)
        LaunchedEffect(entry.id) {
            entrance.animateTo(1f, androidx.compose.animation.core.tween(entranceMs))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 40.dp)
                .graphicsLayer {
                    alpha = entrance.value
                    translationY = (1f - entrance.value) * 14f
                }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(Icons.Rounded.ArrowBack, "Back", onBack)
                Spacer(Modifier.weight(1f))
                RoundIconButton(
                    icon = if (entry.favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favourite",
                    onClick = onToggleFavorite,
                    tint = if (entry.favorite) FavoriteGold else colors.textSecondary
                )
                RoundIconButton(Icons.Rounded.Edit, "Edit entry", onEdit, tint = colors.accent)
                RoundIconButton(Icons.Rounded.Delete, "Delete entry", { confirmDelete = true })
            }

            val canRegenerate = !entry.isDerived && !entry.secretOptional && (
                entry.typeValue == EntryType.TOKEN ||
                    entry.typeValue == EntryType.API ||
                    entry.typeValue == EntryType.SECRET
                )
            if (canRegenerate) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFF1F1F22))
                        .clickable { confirmRegenerate = true }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Regenerate",
                        color = Color(0xFFFF5252),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape(OmniDexTheme.settings.cornerScale))
                    .background(
                        lerp(
                            colors.row,
                            if (OmniDexTheme.settings.matchIconColors) (brand?.tint ?: colors.accent)
                            else colors.accent,
                            0.14f
                        )
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandTile(entry.brandId, entry.title, size = 60.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.title.ifBlank { "Untitled" },
                        color = colors.textPrimary,
                        fontSize = 24.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        listOfNotNull(brand?.name, type.label, entry.variant.takeIf { it.isNotBlank() }, entry.category.takeIf { it.isNotBlank() })
                            .joinToString(" · "),
                        color = colors.textSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            if (entry.isCanary) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagPill("CANARY TRIPWIRE", color = colors.error.copy(alpha = 0.18f))
                    if (entry.policy.isNotEmpty()) TagPill("${entry.policy.size} policies")
                }
            }

            Spacer(Modifier.height(18.dp))
            if (entry.secretOptional) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape(OmniDexTheme.settings.cornerScale))
                        .background(colors.row)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Security,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("No key or token", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("This entry stores provider details only.", color = colors.textSecondary, fontSize = 11.sp)
                    }
                }
            } else {
                ValueCard(
                    type = type,
                    value = plaintext,
                    loaded = plaintextLoaded,
                    revealed = revealed,
                    consumed = entry.isConsumed,
                    onReveal = { requestReveal() },
                    onCopy = onCopy
                )
            }

            policyDeniedReason?.let { reason ->
                Spacer(Modifier.height(8.dp))
                Text(
                    "Access blocked by policy: $reason",
                    color = colors.error,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionTitle("Verification")
            val vStatus = entry.verification
            val vColor = when (vStatus) {
                VerificationStatus.VERIFIED -> VerifiedGreen
                VerificationStatus.FAILED -> colors.error
                VerificationStatus.PARTIAL, VerificationStatus.OVERRIDDEN -> colors.warning
                else -> colors.textSecondary
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape(OmniDexTheme.settings.cornerScale))
                    .background(colors.row)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (vStatus) {
                            VerificationStatus.VERIFIED -> Icons.Rounded.CheckCircle
                            VerificationStatus.FAILED -> Icons.Rounded.ErrorOutline
                            else -> Icons.Rounded.Security
                        },
                        contentDescription = null,
                        tint = vColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            when (vStatus) {
                                VerificationStatus.VERIFIED -> "Verified"
                                VerificationStatus.FAILED -> "Check failed"
                                VerificationStatus.PARTIAL -> "Partially checked"
                                VerificationStatus.OVERRIDDEN -> "Manually approved"
                                VerificationStatus.UNVERIFIED -> "Not verified"
                            },
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (entry.verifiedAt > 0L) "Checked ${relative(entry.verifiedAt)}" else "Run a check before relying on this value",
                            color = colors.textSecondary,
                            fontSize = 10.sp
                        )
                    }
                    TagPill(vStatus.label, color = vColor.copy(alpha = 0.16f))
                }
                if (entry.verificationNote.isNotBlank()) {
                    Text(entry.verificationNote, color = colors.textSecondary, fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.accentSoft)
                            .tactileClickable(pressedScale = 0.95f) {
                                if (!rechecking) {
                                    rechecking = true
                                    verifyScope.launch {
                                        runCatching { onRecheck() }
                                            .onSuccess { onPersistVerification(it) }
                                        rechecking = false
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (rechecking) "Checking…" else "Re-check",
                            color = colors.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (vStatus != VerificationStatus.VERIFIED) {
                        TextButton(onClick = { showOverride = true }) {
                            Text("Override", color = colors.warning, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Type-specific detail blocks
            if (type == EntryType.COLOR) {
                val colorHex = plaintext
                val color = TypeFields.colorOf(colorHex)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(color ?: colors.accent)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text("Hex value", color = colors.textSecondary, fontSize = 12.sp)
                        Text(colorHex, color = colors.textPrimary, fontSize = 14.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(Modifier.weight(1f))
                    RoundIconButton(Icons.Rounded.ContentCopy, "Copy hex", { onCopy() }, tint = colors.accent)
                }
            }

            if (type == EntryType.NUMBER) {
                val unit = extras["unit"] ?: ""
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Number value", color = colors.textSecondary, fontSize = 12.sp)
                        Text(
                            text = "${plaintext}${if (unit.isNotBlank()) " $unit" else ""}",
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    RoundIconButton(Icons.Rounded.ContentCopy, "Copy number", { onCopy() }, tint = colors.accent)
                }
            }

            if (type == EntryType.SSH) {
                val host = extras["host"] ?: ""
                val user = extras["user"] ?: ""
                val port = extras["port"] ?: ""
                val cmd = TypeFields.sshCommand(host, user, port)
                Spacer(Modifier.height(10.dp))
                SettingsRow(
                    title = "SSH command",
                    supporting = cmd,
                    leading = { Icon(Icons.Rounded.Link, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { onCopy() }
                )
            }

            if (type == EntryType.ADB) {
                val pkg = extras["package"] ?: ""
                val serial = extras["serial"] ?: ""
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Target package", color = colors.textSecondary, fontSize = 12.sp)
                        Text(pkg.ifBlank { "—" }, color = colors.textPrimary, fontSize = 14.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Column {
                        Text("Serial", color = colors.textSecondary, fontSize = 12.sp)
                        Text(serial.ifBlank { "—" }, color = colors.textPrimary, fontSize = 14.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                SettingsRow(
                    title = "ADB command",
                    supporting = plaintext.ifBlank { "—" },
                    leading = { Icon(Icons.Rounded.PhoneAndroid, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { onCopy() }
                )
            }

            if (type == EntryType.MODULE) {
                val repo = extras["repo"] ?: ""
                val version = extras["version"] ?: ""
                val source = extras["source"] ?: ""
                Spacer(Modifier.height(10.dp))
                MetaRow("Repository", repo.ifBlank { "—" })
                Spacer(Modifier.height(8.dp))
                MetaRow("Version", version.ifBlank { "—" })
                Spacer(Modifier.height(8.dp))
                MetaRow("Source", source.ifBlank { "—" })
                if (plaintext.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    MetaRow("Download link", plaintext)
                }
            }

            Spacer(Modifier.height(10.dp))
            if (entry.generateUrl.isNotBlank()) {
                SettingsRow(
                    title = "Generated at ${brand?.name ?: "provider"}",
                    supporting = entry.generateUrl,
                    leading = { Icon(Icons.Rounded.OpenInNew, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { onOpenUrl(entry.generateUrl) }
                )
                Spacer(Modifier.height(8.dp))
            }
            if (entry.docsUrl.isNotBlank()) {
                SettingsRow(
                    title = "Documentation",
                    supporting = entry.docsUrl,
                    leading = { Icon(Icons.Rounded.Link, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { onOpenUrl(entry.docsUrl) }
                )
                Spacer(Modifier.height(8.dp))
            }
            if (type == EntryType.LINK && plaintext.isNotBlank()) {
                SettingsRow(
                    title = "Open stored link",
                    supporting = plaintext,
                    leading = { Icon(Icons.Rounded.Link, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { onOpenUrl(plaintext) }
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(14.dp))
            if (type == EntryType.COMPOSITE && isComposerEnabled) {
                SettingsRow(
                    title = "Synthetic Composer",
                    supporting = "Generate an artifact from the bound vault entries",
                    leading = { Icon(Icons.Rounded.Code, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = onOpenComposite
                )
                Spacer(Modifier.height(8.dp))
            }

            if (type.isSecret && !entry.isDerived && !entry.secretOptional) {
                SettingsRow(
                    title = "Derive a scoped token",
                    supporting = "Create a limited child token from this credential",
                    leading = { Icon(Icons.Rounded.CallSplit, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = { showDerive = true }
                )
                Spacer(Modifier.height(8.dp))
            }

            if (entry.history.isNotEmpty()) {
                SettingsRow(
                    title = "Version history",
                    supporting = "${entry.history.size} saved versions · restore after a bad edit",
                    leading = { Icon(Icons.Rounded.History, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                    onClick = onOpenHistory
                )
                Spacer(Modifier.height(8.dp))
            }

            if (entry.policy.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                SectionTitle("Access policy")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape(OmniDexTheme.settings.cornerScale))
                        .background(colors.row)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entry.policy.forEach { policy ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TagPill(policy.type.name.replace('_', ' '))
                            if (!policy.enabled) {
                                Spacer(Modifier.width(8.dp))
                                Text("off", color = colors.textTertiary, fontSize = 11.sp)
                            }
                        }
                    }
                    if (requiresBiometric) {
                        Text(
                            "Biometric confirmation is required before revealing or copying.",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            if (entry.lintFlags.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SectionTitle("Health checks · ${entry.lintFlags.size}")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    entry.lintFlags.forEach { flag ->
                        val tint = when (flag.severity) {
                            Severity.CRITICAL -> colors.error
                            Severity.WARNING -> colors.warning
                            else -> colors.accent
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape(OmniDexTheme.settings.cornerScale))
                                .background(colors.row)
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = tint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(flag.message, color = colors.textPrimary, fontSize = 13.sp)
                                flag.remediation?.let {
                                    Spacer(Modifier.height(2.dp))
                                    Text(it, color = colors.textSecondary, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (derivedEntries.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                SectionTitle("Derived tokens · ${derivedEntries.size}")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    derivedEntries.forEach { child ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape(OmniDexTheme.settings.cornerScale))
                                .background(colors.row)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CallSplit,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    child.title,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (child.isExpired()) TagPill("Expired", color = colors.error.copy(alpha = 0.18f))
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Expires ${expiryLabel(child)} · OmniDex-managed, not provider-issued",
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { onCopyDerived(child) }) {
                                    Text("Copy", color = colors.accent, fontSize = 12.sp)
                                }
                                TextButton(onClick = { onRevokeDerived(child) }) {
                                    Text("Revoke", color = colors.error, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle("Usage")
            SettingsRow(
                title = entry.usage.ifBlank { "No usage notes yet" },
                supporting = if (entry.usage.isBlank()) "Edit this entry to describe how the key is used." else null
            )

            if (entry.permissions.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionTitle("Permissions · ${entry.permissions.size}")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape(OmniDexTheme.settings.cornerScale))
                        .background(colors.row)
                        .padding(14.dp)
                ) {
                    PermissionSummary(brandId = entry.brandId, grants = entry.permissions)
                }
            }

            if (entry.usedByApps.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionTitle("Used by")
                UsedByPills(entry.usedByApps)
            }

            AiCatalog.of(entry.brandId)?.let { info ->
                Spacer(Modifier.height(16.dp))
                SectionTitle("Model info")
                MetaRow("Modality", info.modality)
                Spacer(Modifier.height(8.dp))
                MetaRow("Base URL", info.baseUrl)
                val model = extras["model"]
                if (model != null) {
                    Spacer(Modifier.height(8.dp))
                    MetaRow("Default model", model)
                }
            }

            if (extras.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionTitle("${brand?.name ?: "Provider"} fields")
                val fields = ServiceProfiles.of(entry.brandId, entry.category).fieldsFor(entry.variant)
                extras.forEach { (key, value) ->
                    val def = fields.firstOrNull { it.key == key }
                    MetaRow(
                        label = def?.label ?: key,
                        value = if (def?.secret == true) "••••••••" else value
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Details")
            MetaRow("Account", entry.account.ifBlank { "—" })
            Spacer(Modifier.height(8.dp))
            MetaRow("Used by", entry.usedBy.ifBlank { "Not set" })
            Spacer(Modifier.height(8.dp))
            MetaRow("Environment", entry.environment.ifBlank { "Not set" })
            Spacer(Modifier.height(8.dp))
            MetaRow("Expires", expiryLabel(entry))
            Spacer(Modifier.height(8.dp))
            MetaRow("Copied", if (entry.copyCount == 0) "Never" else "${entry.copyCount}× · last ${relative(entry.lastCopiedAt)}")
            Spacer(Modifier.height(8.dp))
            MetaRow("Updated", relative(entry.updatedAt))

            if (entry.tags.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.tags.forEach { TagPill(it) }
                }
            }

            Spacer(Modifier.height(20.dp))
            PrimaryButton(label = "Edit entry", onClick = onEdit)
        }
    }

    if (confirmRegenerate) {
        AlertDialog(
            onDismissRequest = { confirmRegenerate = false },
            title = { Text("Generate a new value?") },
            text = {
                Text(
                    "This replaces the stored ${type.label.lowercase()} with a fresh random token. " +
                        "The provider still holds the old one until you update it there."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRegenerate = false
                    onRegenerate()
                    revealed = true
                }) { Text("Regenerate") }
            },
            dismissButton = {
                TextButton(onClick = { confirmRegenerate = false }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }

    if (showOverride) {
        AlertDialog(
            onDismissRequest = { showOverride = false },
            title = { Text("Manually approve this entry?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Use this when the provider cannot be checked. The vault shows an amber shield, not a green check.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    ExpressiveTextField(
                        value = overrideNote,
                        onValueChange = { overrideNote = it },
                        label = "Reason (optional)",
                        singleLine = false,
                        minHeight = 64
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onOverride(overrideNote.ifBlank { "Manually approved" })
                    showOverride = false
                }) { Text("Approve") }
            },
            dismissButton = {
                TextButton(onClick = { showOverride = false }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this entry?") },
            text = {
                Text(
                    buildString {
                        append(entry.title.ifBlank { "This entry" })
                        append(" will be removed from the vault. You can undo for a few seconds afterwards.")
                        if (derivedEntries.isNotEmpty()) {
                            append("\n\n")
                            append("${derivedEntries.size} derived token(s) point at this entry and will keep working until revoked.")
                        }
                        if (entry.isCanary) {
                            append("\n\nThis is a canary tripwire; its events stay in the audit log.")
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }

    if (showDerive) {
        AlertDialog(
            onDismissRequest = { showDerive = false },
            title = { Text("Derive a scoped token") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "The new value is an OmniDex-managed HMAC of this secret. It is not issued by the provider and will not be accepted by their API.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    ExpressiveTextField(
                        value = deriveLabel,
                        onValueChange = { deriveLabel = it },
                        label = "Label",
                        placeholder = "ci-deploy"
                    )
                    ExpressiveTextField(
                        value = deriveScope,
                        onValueChange = { deriveScope = it },
                        label = "Scope",
                        placeholder = "read-only"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExpressiveTextField(
                            value = deriveDays,
                            onValueChange = { deriveDays = it.filter(Char::isDigit) },
                            label = "Expires in days",
                            placeholder = "0 = never",
                            modifier = Modifier.weight(1f),
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        )
                        ExpressiveTextField(
                            value = deriveUses,
                            onValueChange = { deriveUses = it.filter(Char::isDigit) },
                            label = "Max copies",
                            placeholder = "0 = unlimited",
                            modifier = Modifier.weight(1f),
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        )
                    }
                    deriveError?.let { Text(it, color = colors.error, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val error = onDeriveToken(
                        deriveLabel.ifBlank { "scoped" },
                        deriveScope.ifBlank { "read-only" },
                        deriveDays.toIntOrNull() ?: 0,
                        deriveUses.toIntOrNull() ?: 0
                    )
                    if (error == null) {
                        showDerive = false
                        deriveError = null
                        deriveLabel = ""
                        deriveScope = "read-only"
                        deriveDays = ""
                        deriveUses = ""
                    } else {
                        deriveError = error
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showDerive = false }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }
}

@Composable
private fun ValueCard(
    type: EntryType,
    value: String,
    loaded: Boolean,
    revealed: Boolean,
    consumed: Boolean = false,
    onReveal: () -> Unit,
    onCopy: () -> Boolean
) {
    val colors = OmniDexTheme.colors
    val shape = rowShape(OmniDexTheme.settings.cornerScale)
    val isJson = type == EntryType.JSON
    val jsonValid = remember(value, isJson) { if (!isJson) null else validateJson(value) }
    val scramble = com.omnidex.app.ui.motion.rememberScrambledReveal(value, revealed)
    var copied by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.row)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when (type) {
                    EntryType.JSON -> "JSON value"
                    EntryType.LINK -> "Stored link"
                    EntryType.NOTE -> "Note"
                    else -> "Secret value"
                },
                color = colors.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            if (jsonValid != null) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    if (jsonValid) "Valid JSON" else "Invalid JSON",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        val masked = if (!loaded || value.isEmpty()) "••••••••••••"
        else if (value.length <= 8) "••••••••" else value.take(4) + "••••••••••" + value.takeLast(4)
        SelectionContainer(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            Text(
                text = when {
                    consumed -> "Consumed · destroyed after first use"
                    type == EntryType.LINK || type == EntryType.NOTE || type == EntryType.JSON ->
                        value.ifBlank { if (loaded) "—" else "••••••••••••" }
                    revealed -> scramble.ifBlank { value }
                    else -> masked
                },
                color = if (consumed) colors.textTertiary else colors.textPrimary,
                fontSize = if (isJson) 12.sp else 15.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = if (isJson) 18.sp else 22.sp
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!consumed && type != EntryType.JSON && type != EntryType.NOTE) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(colors.rowInset)
                        .tactileClickable(pressedScale = 0.94f, onClick = onReveal)
                        .padding(vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.animation.AnimatedContent(
                        targetState = revealed,
                        transitionSpec = {
                            (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
                                androidx.compose.animation.scaleIn(initialScale = 0.6f)) togetherWith
                                (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)))
                        },
                        label = "reveal-icon"
                    ) { shown ->
                        Icon(
                            if (shown) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (revealed) "Hide" else "Reveal", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (!consumed) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .tactileClickable(pressedScale = 0.94f) {
                        if (onCopy()) {
                            copied = true
                            scope.launch {
                                kotlinx.coroutines.delay(1200)
                                copied = false
                            }
                        }
                    }
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = copied,
                    transitionSpec = {
                        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120)) +
                            androidx.compose.animation.scaleIn(initialScale = 0.6f)) togetherWith
                            (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)))
                    },
                    label = "value-copy"
                ) { done ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (done) {
                            com.omnidex.app.ui.motion.AnimatedCheck(
                                visible = true,
                                color = colors.onAccent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = colors.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (done) "Copied" else "Copy",
                            color = colors.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = OmniDexTheme.colors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun MetaRow(label: String, value: String) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .background(colors.row)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.textSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = colors.textPrimary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun validateJson(value: String): Boolean {
    if (value.isBlank()) return false
    return runCatching {
        if (value.trimStart().startsWith("[")) JSONArray(value) else JSONObject(value)
        true
    }.getOrDefault(false)
}

private fun expiryLabel(entry: VaultEntry): String {
    val expires = entry.expiresAt ?: return "Never"
    val date = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(expires))
    return when {
        entry.isExpired() -> "Expired $date"
        entry.expiresSoon() -> "Expires $date"
        else -> date
    }
}

private fun relative(timestamp: Long?): String {
    if (timestamp == null || timestamp == 0L) return "—"
    val diff = System.currentTimeMillis() - timestamp
    val minutes = diff / 60_000
    return when {
        minutes < 1 -> "just now"
        minutes < 60 -> "$minutes min ago"
        minutes < 60 * 24 -> "${minutes / 60} h ago"
        else -> "${minutes / (60 * 24)} d ago"
    }
}
