package com.omnidex.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.omnidex.app.R
import com.omnidex.app.data.AppSettings
import com.omnidex.app.data.WallpaperStore
import com.omnidex.app.data.SwipeAction
import com.omnidex.app.data.autoLockOptions
import com.omnidex.app.domain.EntryType
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.ChipRow
import com.omnidex.app.ui.components.DotSlider
import com.omnidex.app.ui.components.DropdownRow
import com.omnidex.app.ui.components.ExpressiveSegmented
import com.omnidex.app.ui.components.ExpressiveSwitch
import com.omnidex.app.ui.components.ExpressiveTextField
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.ScreenHeader
import com.omnidex.app.ui.components.SectionHeader
import com.omnidex.app.ui.components.SettingsGroup
import com.omnidex.app.ui.components.SettingsRow
import com.omnidex.app.ui.theme.AccentPalette
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.omnidex.app.ui.theme.AppFont
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.appFontFamily
import com.omnidex.app.ui.theme.PaletteStyle

private const val THEMES = "themes"
private const val APPEARANCE = "appearance"
private const val INTERACTION = "interaction"
private const val SECURITY = "security"
private const val DATA = "data"
private const val INTELLIGENCE = "intelligence"

@Composable
fun SettingsScreen(
    settings: AppSettings,
    entryCount: Int,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
    onClearTags: () -> Unit,
    onResetAppearance: () -> Unit,
    onTestBiometrics: () -> Unit,
    onRepairBiometrics: () -> Unit,
    onOpenHealth: () -> Unit = {},
    onOpenMesh: () -> Unit = {},
    onOpenCanary: () -> Unit = {},
    canaryCount: Int = 0,
    onCreateCanary: (EntryType, String) -> Unit = { _, _ -> },
    bottomBar: @Composable () -> Unit,
    onBack: () -> Unit = {}
) {
    val colors = OmniDexTheme.colors
    val context = LocalContext.current
    val expanded = remember {
        mutableStateMapOf(
            THEMES to true,
            APPEARANCE to true,
            INTERACTION to true,
            SECURITY to false,
            INTELLIGENCE to false,
            DATA to false
        )
    }
    val allOpen = listOf(THEMES, APPEARANCE, INTERACTION, SECURITY, INTELLIGENCE, DATA).all { expanded[it] == true }
    var showCanary by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }
    var canaryLabel by remember { mutableStateOf("") }
    var canaryType by remember { mutableStateOf(EntryType.API) }

    AppBackground(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .statusBarsPadding()
                    .padding(bottom = 126.dp)
            ) {
                ScreenHeader(
                    title = "Settings",
                    subtitle = "$entryCount items in the vault",
                    leading = {
                        RoundIconButton(
                            icon = Icons.Rounded.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                    },
                    trailing = {
                        RoundIconButton(
                            icon = if (allOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (allOpen) "Collapse all" else "Expand all",
                            onClick = {
                                val target = !allOpen
                                listOf(THEMES, APPEARANCE, INTERACTION, SECURITY, INTELLIGENCE, DATA).forEach {
                                    expanded[it] = target
                                }
                            },
                            tint = colors.textSecondary
                        )
                    }
                )

                Spacer(Modifier.height(10.dp))
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {

                    // -------------------------------------------------- Themes
                    SectionHeader(
                        icon = Icons.Rounded.Palette,
                        title = "Themes",
                        expanded = expanded[THEMES] == true,
                        onToggle = { expanded[THEMES] = !(expanded[THEMES] ?: true) }
                    )
                    SettingsGroup(expanded[THEMES] == true) {
                        ThemeModeRow(settings, onUpdate)

                        SettingsRow(
                            title = "Use pure black dark theme",
                            supporting = "Only applies in dark mode",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.pureBlack,
                                    onCheckedChange = { value -> onUpdate { it.copy(pureBlack = value) } }
                                )
                            }
                        )

                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(26.dp))
                                .background(colors.row)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                "Accent and dynamic color source",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(14.dp))
                            AccentSwatches(settings.accent) { key ->
                                onUpdate { it.copy(accent = key) }
                            }
                        }

                        SliderRow(
                            title = "Surface transparency",
                            valueLabel = "${(settings.surfaceTransparency * 100).toInt()}%",
                            supporting = "Makes cards and rows reveal the wallpaper underneath.",
                            value = settings.surfaceTransparency,
                            range = 0f..0.6f,
                            onChange = { value -> onUpdate { it.copy(surfaceTransparency = value) } }
                        )
                        SliderRow(
                            title = "Navigation transparency",
                            valueLabel = "${(settings.navTransparency * 100).toInt()}%",
                            supporting = "Glass opacity of the bottom navigation and floating controls.",
                            value = settings.navTransparency,
                            range = 0f..0.7f,
                            onChange = { value -> onUpdate { it.copy(navTransparency = value) } }
                        )

                        WallpaperCard(settings, onUpdate)

                        SettingsRow(
                            title = "Progressive blur",
                            supporting = "Frosted navigation bar and translucent cards",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.progressiveBlur,
                                    onCheckedChange = { value -> onUpdate { it.copy(progressiveBlur = value) } }
                                )
                            }
                        )

                        SettingsRow(
                            title = "Reduce visual effects",
                            supporting = "Drops blur, shadows and motion accents",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.reduceEffects,
                                    onCheckedChange = { value -> onUpdate { it.copy(reduceEffects = value) } }
                                )
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // ---------------------------------------------- Appearance
                    SectionHeader(
                        icon = Icons.Rounded.Style,
                        title = "Appearance",
                        expanded = expanded[APPEARANCE] == true,
                        onToggle = { expanded[APPEARANCE] = !(expanded[APPEARANCE] ?: true) }
                    )
                    SettingsGroup(expanded[APPEARANCE] == true) {
                        SettingsRow(
                            leading = { Icon(Icons.Rounded.TextFields, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            title = "Language & locale",
                            supporting = "Opens Android's per-app language settings",
                            onClick = {
                                val packageUri = Uri.fromParts("package", context.packageName, null)
                                val opened = runCatching {
                                    context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS).setData(packageUri))
                                }.isSuccess
                                if (!opened) {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(packageUri)
                                        )
                                    }
                                }
                            }
                        )

                        SettingsRow(
                            leading = { Icon(Icons.Rounded.TextFields, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            title = "Font in use",
                            supporting = AppFont.from(settings.font).detail,
                            trailing = {
                                Text(
                                    AppFont.from(settings.font).label,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            },
                            onClick = { showFontPicker = true }
                        )

                        SliderRow(
                            title = "UI scale",
                            valueLabel = "${(settings.uiScale * 100).toInt()}%",
                            supporting = "Scales text and spacing together",
                            value = settings.uiScale,
                            range = 0.8f..1.2f,
                            onChange = { value -> onUpdate { it.copy(uiScale = value) } }
                        )

                        SliderRow(
                            title = "Card corners",
                            valueLabel = "${(settings.cornerScale * 100).toInt()}%",
                            supporting = null,
                            value = settings.cornerScale,
                            range = 0.6f..1.8f,
                            onChange = { value -> onUpdate { it.copy(cornerScale = value) } }
                        )

                                                                                                                        SettingsRow(
                            title = "Compact vault rows",
                            supporting = "Denser list: smaller tiles and one line per entry",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.compactRows,
                                    onCheckedChange = { value -> onUpdate { it.copy(compactRows = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Show used-by app icon in vault",
                            supporting = "Puts the Android app icon beside the trust badge",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.showUsedByIcon,
                                    onCheckedChange = { value -> onUpdate { it.copy(showUsedByIcon = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Reset appearance",
                            supporting = "Restores colours, corners and scale. Entries are kept.",
                            onClick = onResetAppearance
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // --------------------------------------------- Interaction
                    SectionHeader(
                        icon = Icons.Rounded.Gesture,
                        title = "Interaction",
                        expanded = expanded[INTERACTION] == true,
                        onToggle = { expanded[INTERACTION] = !(expanded[INTERACTION] ?: true) }
                    )
                    SettingsGroup(expanded[INTERACTION] == true) {
                        SettingsRow(
                            title = "Enable tactile feedback",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.tactile,
                                    onCheckedChange = { value -> onUpdate { it.copy(tactile = value) } }
                                )
                            }
                        )
                        SliderRow(
                            title = "Animation speed",
                            valueLabel = "${(settings.animationScale * 100).toInt()}%",
                            supporting = "Scales every screen transition, press bounce and reveal",
                            value = settings.animationScale,
                            range = 0.5f..1.5f,
                            onChange = { value -> onUpdate { it.copy(animationScale = value) } }
                        )
                        SettingsRow(
                            title = "Confirm before exiting",
                            supporting = "Ask before the back button closes OmniDex",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.confirmExit,
                                    onCheckedChange = { value -> onUpdate { it.copy(confirmExit = value) } }
                                )
                            }
                        )
                        SettingsRow {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DropdownRow(
                                    label = "Right swipe action",
                                    value = SwipeAction.from(settings.rightSwipe).label,
                                    options = SwipeAction.selectable.map { it.label },
                                    onSelect = { label ->
                                        onUpdate {
                                            it.copy(
                                                rightSwipe = (SwipeAction.selectable.firstOrNull { s -> s.label == label }
                                                    ?: SwipeAction.NONE).key
                                            )
                                        }
                                    }
                                )
                                DropdownRow(
                                    label = "Left swipe action",
                                    value = SwipeAction.from(settings.leftSwipe).label,
                                    options = SwipeAction.selectable.map { it.label },
                                    onSelect = { label ->
                                        onUpdate {
                                            it.copy(
                                                leftSwipe = (SwipeAction.selectable.firstOrNull { s -> s.label == label }
                                                    ?: SwipeAction.NONE).key
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // ------------------------------------------------ Security
                    SectionHeader(
                        icon = Icons.Rounded.Shield,
                        title = "Security",
                        expanded = expanded[SECURITY] == true,
                        onToggle = { expanded[SECURITY] = !(expanded[SECURITY] ?: true) }
                    )
                    SettingsGroup(expanded[SECURITY] == true) {
                        SettingsRow(
                            title = "Biometric unlock",
                            help = "Uses the phone fingerprint or face to unwrap the vault key instead of typing the password.",
                            supporting = "Keeps the master key inside the Keystore",
                            leading = { Icon(Icons.Rounded.Fingerprint, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.biometric,
                                    onCheckedChange = { value -> onUpdate { it.copy(biometric = value) } }
                                )
                            }
                        )
                        SettingsRow {
                            DropdownRow(
                                label = "Auto-lock",
                                value = autoLockOptions.firstOrNull { it.first == settings.autoLockSeconds }?.second
                                    ?: "${settings.autoLockSeconds}s",
                                options = autoLockOptions.map { it.second },
                                onSelect = { label ->
                                    val seconds = autoLockOptions.firstOrNull { it.second == label }?.first ?: 60
                                    onUpdate { it.copy(autoLockSeconds = seconds) }
                                },
                                leading = {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                        SettingsRow(
                            title = "Clear clipboard after 45s",
                            supporting = "Copied secrets are wiped automatically",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.clipboardClear,
                                    onCheckedChange = { value -> onUpdate { it.copy(clipboardClear = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Allow screenshots",
                            supporting = "On exposes the vault to screen capture and recordings",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.allowScreenshots,
                                    onCheckedChange = { value -> onUpdate { it.copy(allowScreenshots = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Allow online provider checks",
                            supporting = "Only used when you tap Verify before saving; no automatic requests",
                            help = "Sends the credential to its own provider over HTTPS to confirm it works. Nothing is logged or uploaded anywhere else.",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.allowOnlineChecks,
                                    onCheckedChange = { value -> onUpdate { it.copy(allowOnlineChecks = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Save website data & cookies",
                            supporting = "Keeps console logins between visits; off clears them on close",
                            help = "Stores cookies and local storage from the in-app console viewer. Provider sessions can be sensitive; leave this off unless you need to stay signed in.",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.saveWebData,
                                    onCheckedChange = { value -> onUpdate { it.copy(saveWebData = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Test biometric unlock",
                            supporting = "Runs the prompt now and reports the exact result",
                            leading = {
                                Icon(
                                    Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = onTestBiometrics
                        )
                        SettingsRow(
                            title = "Repair biometric unlock",
                            supporting = "Stores the wrapped key using the open session — no password needed",
                            leading = {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            onClick = onRepairBiometrics
                        )
                        SettingsRow(
                            title = "Policy-Gated Access",
                            help = "Blocks opening an entry unless a condition holds, such as time window, charging or not-rooted.",
                            supporting = "Time/context-based access rules",
                            leading = { Icon(Icons.Rounded.Policy, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.policyEngineEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(policyEngineEnabled = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Deny production entries by default",
                            supporting = "Entries marked with a \"prod\" category need an explicit policy to open",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.policyDefaultDenyForProduction,
                                    onCheckedChange = { value -> onUpdate { it.copy(policyDefaultDenyForProduction = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Canary Tripwires",
                            supporting = "Synthetic honeypot credentials",
                            help = "Creates fake keys. If one is ever copied, exported or used, OmniDex records an alert, which means something leaked.",
                            leading = { Icon(Icons.Rounded.BugReport, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.canaryEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(canaryEnabled = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Show canary count in Settings",
                            supporting = if (settings.canaryShowCount) "$canaryCount planted" else "Hide the number of tripwires",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.canaryShowCount,
                                    onCheckedChange = { value -> onUpdate { it.copy(canaryShowCount = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Create canary",
                            supporting = if (settings.canaryShowCount) "$canaryCount planted" else "Plant a fake credential",
                            leading = { Icon(Icons.Rounded.BugReport, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = {
                                if (!settings.canaryEnabled) {
                                    onUpdate { it.copy(canaryEnabled = true) }
                                }
                                showCanary = true
                            }
                        )
                        SettingsRow(
                            title = "Canary Events",
                            supporting = if (canaryCount > 0) "$canaryCount planted · view tripwire alerts" else "View tripwire alerts",
                            leading = { Icon(Icons.Rounded.Warning, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = onOpenCanary
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // ------------------------------------------- Intelligence
                    SectionHeader(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Intelligence",
                        expanded = expanded[INTELLIGENCE] == true,
                        onToggle = { expanded[INTELLIGENCE] = !(expanded[INTELLIGENCE] ?: true) }
                    )
                    SettingsGroup(expanded[INTELLIGENCE] == true) {
                        SettingsRow(
                            title = "Context Projection",
                            supporting = "Proactively surface relevant entries based on app/context",
                            help = "Looks at which app is in the foreground and offers the credentials that app probably needs. Stays on-device and never leaves the vault.",
                            leading = { Icon(Icons.Rounded.Visibility, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.contextProjectionEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(contextProjectionEnabled = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Ephemeral Sessions",
                            supporting = "Time-limited credential injection for CI/debug",
                            help = "Hands out short-lived copies of a secret with an expiry time, so a terminal or CI job never holds the long-lived key.",
                            leading = { Icon(Icons.Rounded.Timer, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.sessionInjectionEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(sessionInjectionEnabled = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Credential Health",
                            supporting = "On-device linting for weak/stale credentials",
                            help = "Checks each entry for short values, old keys and missing expiry. The check runs locally and nothing is uploaded.",
                            leading = { Icon(Icons.Rounded.Warning, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.credentialLintEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(credentialLintEnabled = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Deep-scan every provider",
                            supporting = "Applies provider-specific rules (JWT shape, key prefixes) to all brands",
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.credentialLintDeepScanProviders.isNotEmpty(),
                                    onCheckedChange = { value ->
                                        onUpdate {
                                            it.copy(
                                                credentialLintDeepScanProviders =
                                                    if (value) com.omnidex.app.ui.brand.BrandCatalog.credentialBrands
                                                        .map { brand -> brand.id }
                                                        .toSet()
                                                    else emptySet()
                                            )
                                        }
                                    }
                                )
                            }
                        )
                        SettingsRow(
                            title = "View Health Report",
                            supporting = "See all lint findings",
                            leading = { Icon(Icons.Rounded.Shield, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = onOpenHealth
                        )
                        SettingsRow(
                            title = "Credential Mesh",
                            supporting = "Visual dependency graph of credentials",
                            help = "Draws which keys are used by the same app or service, so you can see what breaks if you rotate one.",
                            leading = { Icon(Icons.Rounded.AccountTree, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = onOpenMesh
                        )
                        SettingsRow(
                            title = "Credential Time-Machine",
                            supporting = "History, diffs & rotation rehearsal",
                            help = "Keeps encrypted past versions of an entry so you can compare, roll back or rehearse a rotation.",
                            leading = { Icon(Icons.Rounded.History, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.timeMachineEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(timeMachineEnabled = value) } }
                                )
                            }
                        )
                        SettingsRow(
                            title = "Synthetic Composer",
                            supporting = "Generate composite artifacts",
                            help = "Combines several entries into one artifact, such as a config block or an .env line, using a template you pick.",
                            leading = { Icon(Icons.Rounded.Build, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            trailing = {
                                ExpressiveSwitch(
                                    checked = settings.composerEnabled,
                                    onCheckedChange = { value -> onUpdate { it.copy(composerEnabled = value) } }
                                )
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // ---------------------------------------------------- Data
                    SectionHeader(
                        icon = Icons.Rounded.Widgets,
                        title = "Vault data",
                        expanded = expanded[DATA] == true,
                        onToggle = { expanded[DATA] = !(expanded[DATA] ?: true) }
                    )
                    SettingsGroup(expanded[DATA] == true) {
                        SettingsRow(
                            title = "Export encrypted vault",
                            supporting = "JSON file, passphrase protected",
                            leading = { Icon(Icons.Rounded.Upload, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = onExport
                        )
                        SettingsRow(
                            title = "Import vault",
                            supporting = "Merge an encrypted backup",
                            leading = { Icon(Icons.Rounded.Download, null, tint = colors.accent, modifier = Modifier.size(20.dp)) },
                            onClick = onImport
                        )
                        SettingsRow(
                            title = "Reset vault",
                            supporting = "Deletes every entry and the master key",
                            leading = { Icon(Icons.Rounded.SettingsBrightness, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp)) },
                            onClick = onReset
                        )
                        SettingsRow(
                            title = "Clear tag history",
                            supporting = "${settings.knownTags.size} remembered tags · entries keep theirs",
                            leading = { Icon(Icons.Rounded.LocalOffer, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp)) },
                            onClick = onClearTags
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    SettingsFooter()
                    Spacer(Modifier.height(18.dp))
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) { bottomBar() }
        }
    }

    if (showFontPicker) {
        FontPickerDialog(
            selected = AppFont.from(settings.font),
            onSelect = { font ->
                onUpdate { it.copy(font = font.key) }
                showFontPicker = false
            },
            onDismiss = { showFontPicker = false }
        )
    }

    if (showCanary) {
        AlertDialog(
            onDismissRequest = { showCanary = false },
            title = { Text("Plant a canary") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "The fake credential looks real but is never used. Copying, exporting or injecting it records an alert.",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                    ExpressiveTextField(
                        value = canaryLabel,
                        onValueChange = { canaryLabel = it },
                        label = "Label",
                        placeholder = "prod-deploy"
                    )
                    Text("Credential shape", color = colors.textSecondary, fontSize = 12.sp)
                    ChipRow(
                        options = listOf(EntryType.API, EntryType.TOKEN, EntryType.SECRET, EntryType.JSON),
                        selected = canaryType,
                        label = { it.label },
                        onSelect = { canaryType = it }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onCreateCanary(canaryType, canaryLabel.ifBlank { "tripwire" })
                    showCanary = false
                    canaryLabel = ""
                    canaryType = EntryType.API
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCanary = false }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }
}

@Composable
private fun FontPickerDialog(
    selected: AppFont,
    onSelect: (AppFont) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = OmniDexTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose a font") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AppFont.entries.forEach { font ->
                    val isSelected = font == selected
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isSelected) colors.accentSoft else colors.rowInset)
                            .clickable { onSelect(font) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            font.label,
                            color = if (isSelected) colors.accent else colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "The quick brown fox · 0123",
                            color = colors.textSecondary,
                            fontSize = 15.sp,
                            fontFamily = appFontFamily(font)
                        )
                        Text(font.detail, color = colors.textTertiary, fontSize = 10.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
        containerColor = colors.rowStrong
    )
}

@Composable
private fun WallpaperCard(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit
) {
    val colors = OmniDexTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = colors.canvas.luminance() < 0.5f
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val revision = withContext(Dispatchers.IO) { WallpaperStore.save(context, uri) }
                if (revision != null) {
                    onUpdate { it.copy(wallpaper = "custom", wallpaperRevision = revision) }
                }
            }
        }
    }
    val customFile = remember(settings.wallpaper, settings.wallpaperRevision) {
        if (WallpaperStore.exists(context)) WallpaperStore.file(context) else null
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(colors.row)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text("Wallpaper", color = colors.textPrimary, fontSize = 16.sp)
        Text(
            "Defaults follow the light and dark theme. A custom image is copied into the app.",
            color = colors.textSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WallpaperThumb(
                modifier = Modifier.weight(1f),
                label = "Light",
                selected = settings.wallpaper == "default" && !dark,
                painter = painterResource(R.drawable.wallpaper_light),
                onClick = { onUpdate { it.copy(wallpaper = "default") } }
            )
            WallpaperThumb(
                modifier = Modifier.weight(1f),
                label = "Dark",
                selected = settings.wallpaper == "default" && dark,
                painter = painterResource(R.drawable.wallpaper_dark),
                onClick = { onUpdate { it.copy(wallpaper = "default") } }
            )
            WallpaperThumb(
                modifier = Modifier.weight(1f),
                label = "Custom",
                selected = settings.wallpaper == "custom",
                painter = null,
                customFile = customFile,
                onClick = {
                    if (customFile != null) {
                        onUpdate { it.copy(wallpaper = "custom") }
                    } else {
                        picker.launch("image/*")
                    }
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.omnidex.app.ui.components.SecondaryButton(
                label = "Choose image…",
                onClick = { picker.launch("image/*") },
                modifier = Modifier.weight(1f)
            )
            if (settings.wallpaper == "custom") {
                TextButton(onClick = {
                    WallpaperStore.clear(context)
                    onUpdate { it.copy(wallpaper = "default", wallpaperRevision = 0L) }
                }) { Text("Use default", color = colors.textSecondary, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(6.dp))
        SliderRow(
            title = "Wallpaper dim",
            valueLabel = "${(settings.wallpaperDim * 100).toInt()}%",
            supporting = "Darkens the image so text and cards stay readable",
            value = settings.wallpaperDim,
            range = 0f..0.6f,
            onChange = { value -> onUpdate { it.copy(wallpaperDim = value) } }
        )
    }
}

@Composable
private fun WallpaperThumb(
    label: String,
    selected: Boolean,
    painter: androidx.compose.ui.graphics.painter.Painter?,
    customFile: java.io.File? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OmniDexTheme.colors
    Column(
        modifier = modifier
            .widthIn(min = 80.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (selected) Modifier.border(2.dp, colors.accent, RoundedCornerShape(18.dp))
                else Modifier.border(1.dp, colors.hairline, RoundedCornerShape(18.dp))
            )
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val shape = RoundedCornerShape(14.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(shape)
                .background(colors.rowInset),
            contentAlignment = Alignment.Center
        ) {
            when {
                customFile != null -> coil.compose.AsyncImage(
                    model = coil.request.ImageRequest.Builder(LocalContext.current)
                        .data(customFile)
                        .memoryCacheKey("wallpaper-${customFile.lastModified()}")
                        .build(),
                    contentDescription = label,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(74.dp)
                )
                painter != null -> androidx.compose.foundation.Image(
                    painter = painter,
                    contentDescription = label,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(74.dp)
                )
                else -> Icon(
                    Icons.Rounded.Palette,
                    contentDescription = label,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            color = if (selected) colors.accent else colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun ThemeModeRow(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit
) {
    ExpressiveSegmented(
        options = listOf("system", "light", "dark"),
        selected = settings.themeMode,
        label = { mode -> mode.replaceFirstChar { it.uppercase() } },
        icon = { mode ->
            when (mode) {
                "light" -> Icons.Rounded.LightMode
                "dark" -> Icons.Rounded.DarkMode
                else -> Icons.Rounded.AutoAwesome
            }
        },
        onSelect = { mode -> onUpdate { it.copy(themeMode = mode) } }
    )
}

@Composable
private fun AccentSwatches(selected: String, onSelect: (String) -> Unit) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Swatch(
            color = colors.rowInset,
            selected = selected == AccentPalette.DYNAMIC.key || selected == AccentPalette.MONO.key,
            onClick = {
                onSelect(
                    if (selected == AccentPalette.DYNAMIC.key) AccentPalette.MONO.key else AccentPalette.DYNAMIC.key
                )
            },
            icon = Icons.Rounded.Palette
        )
        AccentPalette.swatches.forEach { accent ->
            Swatch(
                color = accent.swatch,
                selected = selected == accent.key,
                onClick = { onSelect(accent.key) }
            )
        }
    }
}

@Composable
private fun Swatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null
) {
    val colors = OmniDexTheme.colors
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(color)
            .then(
                if (selected) Modifier.border(3.dp, colors.textPrimary.copy(alpha = 0.55f), CircleShape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = "Dynamic color", tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    valueLabel: String,
    supporting: String?,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val colors = OmniDexTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(colors.row)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = colors.textPrimary, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(valueLabel, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
        if (supporting != null) {
            Text(supporting, color = colors.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.height(6.dp))
        DotSlider(value = value, onValueChange = onChange, range = range)
    }
}
