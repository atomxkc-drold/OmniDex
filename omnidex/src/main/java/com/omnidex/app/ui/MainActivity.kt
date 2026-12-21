package com.omnidex.app

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.omnidex.app.crypto.ExportManager
import com.omnidex.app.data.AppSettings
import com.omnidex.app.data.SecurePrefs
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.security.AccessPolicyEngine
import com.omnidex.app.ui.SetupScreen
import com.omnidex.app.ui.UnlockScreen
import com.omnidex.app.ui.biometric.BiometricGate
import com.omnidex.app.ui.components.BottomPillNav
import com.omnidex.app.ui.components.NavItem
import com.omnidex.app.ui.components.UndoBanner
import com.omnidex.app.ui.screens.AddEditScreen
import com.omnidex.app.ui.screens.CanaryEventScreen
import com.omnidex.app.ui.screens.CategoriesScreen
import com.omnidex.app.ui.screens.CompositeDetailScreen
import com.omnidex.app.ui.screens.EntryDetailScreen
import com.omnidex.app.ui.screens.ExportScreen
import com.omnidex.app.ui.screens.HealthReportScreen
import com.omnidex.app.ui.screens.HistoryScreen
import com.omnidex.app.ui.screens.InsightsScreen
import com.omnidex.app.ui.screens.ActivityScreen
import com.omnidex.app.ui.screens.ProviderSearchScreen
import com.omnidex.app.ui.screens.ProviderDetailScreen
import com.omnidex.app.ui.screens.ImportScreen
import com.omnidex.app.ui.screens.MeshScreen
import com.omnidex.app.ui.screens.SettingsScreen
import com.omnidex.app.ui.screens.VaultScreen
import kotlinx.coroutines.launch
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.viewmodels.VaultViewModel

class MainActivity : FragmentActivity() {

    private val viewModel: VaultViewModel by viewModels()
    private var gate: BiometricGate? = null
    private var backgroundedAt = 0L
    private var biometricPrompted = false
    private var biometricTesting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        makeSystemBarsTransparent()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.allowScreenshots) {
                applyScreenSecurity(settings.allowScreenshots)
            }
            LaunchedEffect(settings.saveWebData) {
                if (!settings.saveWebData) {
                    com.omnidex.app.security.WebDataCleaner.clear(this@MainActivity)
                }
            }
            OmniDexTheme(settings) {
                val lockState by viewModel.lockState.collectAsStateWithLifecycle()
                AppRoot(
                    viewModel = viewModel,
                    settings = settings,
                    lockState = lockState,
                    onRequestBiometric = { promptBiometric(settings) }
                )
            }
        }
    }

    private fun promptBiometric(settings: AppSettings, force: Boolean = false) {
        if (!settings.biometric && !force) return
        if (biometricPrompted && !force) return
        biometricPrompted = true
        biometricTesting = force
        val next = BiometricGate(
            activity = this,
            onUnlocked = { key ->
                lifecycleScope.launch {
                    viewModel.unlockWithBiometricKey(key)
                    if (biometricTesting) toast("Biometric unlock works")
                    biometricTesting = false
                }
            },
            onError = { message ->
                biometricPrompted = false
                toast(if (biometricTesting) "Biometric test: $message" else message)
                biometricTesting = false
            }
        )
        gate?.shutdown()
        gate = next
        next.authenticate()
    }

    private fun promptPolicyBiometric(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val bio = BiometricManager.Authenticators.BIOMETRIC_WEAK
        val credential = BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val strong = runCatching {
            manager.canAuthenticate(bio or credential) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        val weak = runCatching {
            manager.canAuthenticate(bio) == BiometricManager.BIOMETRIC_SUCCESS
        }.getOrDefault(false)
        if (!strong && !weak) {
            toast("Set up a screen lock or biometrics for this entry")
            return
        }
        val allowed = if (strong) bio or credential else bio
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Confirm access")
            .setSubtitle("This credential is protected by an access policy")
            .setAllowedAuthenticators(allowed)
            .setConfirmationRequired(false)
            .apply { if (!strong) setNegativeButtonText("Cancel") }
            .build()
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    toast(errString.toString())
                }
            }
        )
        prompt.authenticate(info)
    }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    /** Bars stay transparent so the app gradient runs edge to edge. */
    private fun makeSystemBarsTransparent() {
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
    }

    private fun applyScreenSecurity(allowScreenshots: Boolean) {
        if (allowScreenshots) {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onStart() {
        super.onStart()
        biometricPrompted = false
        val timeoutMs = viewModel.settings.value.autoLockSeconds * 1000L
        val now = SystemClock.elapsedRealtime()
        if (backgroundedAt > 0 && now - backgroundedAt >= timeoutMs) viewModel.lock()
        backgroundedAt = 0L
    }

    override fun onStop() {
        backgroundedAt = SystemClock.elapsedRealtime()
        gate?.shutdown()
        gate = null
        biometricPrompted = false
        if (viewModel.settings.value.autoLockSeconds == 0) viewModel.lock()
        super.onStop()
    }

    override fun onDestroy() {
        gate?.shutdown()
        gate = null
        super.onDestroy()
    }

    @Composable
    private fun AppRoot(
        viewModel: VaultViewModel,
        settings: AppSettings,
        lockState: VaultViewModel.LockState,
        onRequestBiometric: () -> Unit
    ) {
        // Back stack: every push keeps the page underneath, so a back gesture
        // always returns to where the user came from instead of resetting.
        val backStack = remember { mutableStateListOf<Screen>(Screen.Vault) }
        val screen = backStack.last()
        var goingBack by remember { mutableStateOf(false) }

        fun navigate(to: Screen) {
            if (to == screen) return
            goingBack = false
            backStack.add(to)
        }

        fun resetTo(to: Screen, animateBack: Boolean = false) {
            goingBack = animateBack
            backStack.clear()
            backStack.add(to)
        }

        fun goBack(): Boolean {
            if (backStack.size <= 1) return false
            goingBack = true
            backStack.removeAt(backStack.lastIndex)
            return true
        }

        /** Back to the previous page, falling back to [fallback] on a fresh stack. */
        fun backTo(fallback: Screen) {
            if (!goBack()) resetTo(fallback, animateBack = true)
        }
        var webUrl by remember { mutableStateOf<String?>(null) }
        var vaultQuery by remember { mutableStateOf("") }
        var confirmReset by remember { mutableStateOf(false) }
        var showExitConfirm by remember { mutableStateOf(false) }
        var setupError by remember { mutableStateOf<String?>(null) }
        var unlockError by remember { mutableStateOf<String?>(null) }
        var authBusy by remember { mutableStateOf(false) }
        val authScope = rememberCoroutineScope()

        val entries by viewModel.entries.collectAsStateWithLifecycle()
        val activeSessions by viewModel.activeSessions.collectAsStateWithLifecycle()
        val deletedEntry by viewModel.deleted.collectAsStateWithLifecycle()
        val motionScale = com.omnidex.app.ui.motion.LocalMotionScale.current.coerceIn(0.5f, 1.6f)

        fun performCopy(entry: VaultEntry): Boolean {
            val error = viewModel.copyText(entry.id, "", entry.title)
            if (error != null) {
                toast(error)
                return false
            }
            if (entry.burnAfterRead && !entry.isConsumed) viewModel.consumeOnce(entry.id)
            toast(if (settings.clipboardClear) "Copied · clears in 45s" else "Copied")
            return true
        }

        fun copyEntry(entry: VaultEntry): Boolean {
            if (entry.burnAfterRead && entry.isConsumed) {
                toast("This secret was consumed")
                return false
            }
            val decision = viewModel.evaluatePolicy(entry)
            if (!decision.allow) {
                toast(decision.reason.ifBlank { "Access denied by policy" })
                return false
            }
            if (AccessPolicyEngine.RequiredAction.AUTHENTICATE_BIOMETRIC in decision.requiredActions) {
                promptPolicyBiometric { performCopy(entry) }
                return false
            }
            return performCopy(entry)
        }

        fun handleOpen(url: String) {
            if (!com.omnidex.app.security.WebLinkPolicy.isAllowed(url)) {
                toast("Only HTTPS links open in the app viewer")
                return
            }
            // Console/docs links always open inside the app viewer.
            webUrl = url
        }

        BackHandler(enabled = true) {
            when {
                showExitConfirm -> showExitConfirm = false
                webUrl != null -> webUrl = null
                backStack.size > 1 -> goBack()
                screen != Screen.Vault -> resetTo(Screen.Vault, animateBack = true)
                settings.confirmExit -> showExitConfirm = true
                else -> {
                    viewModel.lock()
                    finish()
                }
            }
        }

        LaunchedEffect(lockState) {
            if (lockState == VaultViewModel.LockState.LOCKED) {
                resetTo(Screen.Vault)
                webUrl = null
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
            if (lockState == VaultViewModel.LockState.UNLOCKED) {
                viewModel.refreshProjection(this@MainActivity)
            }
        }

        when (lockState) {
            VaultViewModel.LockState.SETUP -> SetupScreen(
                onCreate = { password ->
                    if (!authBusy) {
                        authBusy = true
                        authScope.launch {
                            setupError = viewModel.setupVault(password)
                            authBusy = false
                        }
                    }
                },
                error = setupError,
                busy = authBusy
            )

            VaultViewModel.LockState.LOCKED -> {
                val biometricReady = settings.biometric &&
                    remember(lockState) { SecurePrefs.getWrappedMasterKey(this@MainActivity) != null }
                LaunchedEffect(biometricReady) {
                    if (biometricReady) onRequestBiometric()
                }
                LifecycleEventEffect(Lifecycle.Event.ON_START) {
                    if (biometricReady) onRequestBiometric()
                }
                UnlockScreen(
                    error = unlockError,
                    biometricAvailable = biometricReady,
                    biometricNotice = if (settings.biometric && !biometricReady) {
                        "Unlock with your master password once to enable biometrics."
                    } else null,
                    onSubmitPassword = { password ->
                        if (!authBusy) {
                            authBusy = true
                            authScope.launch {
                                unlockError = viewModel.unlockWithPassword(password)
                                authBusy = false
                            }
                        }
                    },
                    onBiometric = onRequestBiometric,
                    busy = authBusy
                )
            }

            VaultViewModel.LockState.UNLOCKED -> {
                val bottomBar: @Composable () -> Unit = {
                    BottomPillNav(
                        items = navItems,
                        selectedKey = when (screen) {
                            is Screen.Categories -> "categories"
                            is Screen.Insights -> "insights"
                            is Screen.Activity -> "activity"
                            is Screen.Settings, is Screen.Export, is Screen.Import, Screen.Health -> "settings"
                            else -> "vault"
                        },
                        onSelect = { item ->
                            val target = when (item.key) {
                                "vault" -> Screen.Vault
                                "categories" -> Screen.Categories
                                "insights" -> Screen.Insights
                                "activity" -> Screen.Activity
                                else -> Screen.Settings
                            }
                            val order = listOf(Screen.Vault, Screen.Categories, Screen.Insights, Screen.Activity)
                            val from = order.indexOfFirst { it == screen }
                            val to = order.indexOfFirst { it == target }
                            resetTo(target, animateBack = from >= 0 && to >= 0 && to < from)
                        }
                    )
                }

                val projectionEntries by viewModel.projectionEntries.collectAsState()
                var showSessionSheet by remember { mutableStateOf(false) }

                val tabs = listOf(Screen.Vault, Screen.Categories, Screen.Insights, Screen.Activity, Screen.Settings)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(screen) {
                            // A sideways swipe anywhere that is not already a
                            // horizontal scroller flips between the main tabs.
                            val threshold = 90.dp.toPx()
                            var total = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { total = 0f },
                                onHorizontalDrag = { _, delta -> total += delta },
                                onDragEnd = {
                                    val index = tabs.indexOfFirst { it == screen }
                                    if (index >= 0 && kotlin.math.abs(total) > threshold) {
                                        val next = if (total < 0f) index + 1 else index - 1
                                        if (next in tabs.indices) {
                                            resetTo(tabs[next], animateBack = next < index)
                                        }
                                    }
                                    total = 0f
                                },
                                onDragCancel = { total = 0f }
                            )
                        }
                ) {
                AnimatedContent(
                    targetState = screen,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        // Push slides in from the right, back slides the other way.
                        val direction = if (goingBack) -1 else 1
                        val enterMs = (300 * motionScale).toInt().coerceAtLeast(60)
                        val exitMs = (220 * motionScale).toInt().coerceAtLeast(50)
                        (slideInHorizontally(tween(enterMs)) { width -> width * direction / 2 } +
                            fadeIn(tween(exitMs))) togetherWith
                            (slideOutHorizontally(tween(exitMs)) { width -> -width * direction / 4 } +
                                fadeOut(tween(exitMs)))
                    },
                    label = "screen"
                ) { current ->
                when (current) {
                    Screen.Vault -> VaultScreen(
                        entries = entries,
                        onOpenEntry = { navigate(Screen.Detail(it)) },
                        onAdd = { navigate(Screen.Add(null)) },
                        onToggleFavorite = viewModel::toggleFavorite,
                        onCopy = { entry -> copyEntry(entry) },
                        onDelete = { entry -> viewModel.deleteEntry(entry.id) },
                        initialQuery = vaultQuery,
                        bottomBar = bottomBar,
                        projectionEntries = projectionEntries,
                        onRefreshProjection = { viewModel.refreshProjection(this@MainActivity) },
                        onDismissProjection = { viewModel.dismissProjection() },
                        onOpenProjection = { entry -> navigate(Screen.Detail(entry.id)) },
                        showSessionSheet = showSessionSheet,
                        onShowSessionSheet = { showSessionSheet = it },
                        onStartSession = { scope, ttl, ids, target ->
                            val err = viewModel.startSession(scope, ttl, ids, target)
                            if (err != null) toast(err) else toast("Session started")
                        },
                        activeSessions = activeSessions,
                        onInjectSession = { id ->
                            val message = viewModel.injectSession(id)
                            toast(message ?: "Session injected · clipboard clears in 5s")
                        },
                        onEndSession = { id ->
                            viewModel.endSession(id)
                            toast("Session ended")
                        },
                        onPeek = { entry -> navigate(Screen.Detail(entry.id, reveal = true)) },
                        onEditEntry = { entry -> navigate(Screen.Edit(entry.id)) },
                        onOpenConsole = { entry ->
                            if (entry.generateUrl.isNotBlank()) handleOpen(entry.generateUrl)
                            else navigate(Screen.Detail(entry.id))
                        },
                        onAddType = { type -> navigate(Screen.Add(null, type.key)) },
                        onSearchProviders = { navigate(Screen.Providers) },
                        onOpenSettings = { navigate(Screen.Settings) }
                    )

                    Screen.Insights -> InsightsScreen(
                        entries = entries,
                        onOpenEntry = { navigate(Screen.Detail(it)) },
                        onOpenHealth = { navigate(Screen.Health) },
                        onOpenMesh = { navigate(Screen.Mesh) },
                        onOpenSettings = { navigate(Screen.Settings) },
                        bottomBar = bottomBar
                    )

                    Screen.Activity -> ActivityScreen(
                        onOpenSettings = { navigate(Screen.Settings) },
                        bottomBar = bottomBar
                    )

                    Screen.Providers -> ProviderSearchScreen(
                        onBack = { backTo(Screen.Vault) },
                        onPickBrand = { brandId ->
                            if (brandId == null) navigate(Screen.Add(null))
                            else navigate(Screen.Provider(brandId))
                        }
                    )

                    is Screen.Provider -> ProviderDetailScreen(
                        brandId = current.brandId,
                        onBack = { backTo(Screen.Providers) },
                        onOpenUrl = { handleOpen(it) },
                        onAdd = { navigate(Screen.Add(current.brandId)) }
                    )

                    Screen.Categories -> CategoriesScreen(
                        entries = entries,
                        onSearchProviders = { navigate(Screen.Providers) },
                        onOpenSettings = { navigate(Screen.Settings) },
                        onOpenCategory = { category ->
                            vaultQuery = category
                            resetTo(Screen.Vault, animateBack = true)
                        },
                        onOpenProvider = { name ->
                            vaultQuery = name
                            resetTo(Screen.Vault, animateBack = true)
                        },
                        bottomBar = bottomBar
                    )

                    Screen.Settings -> SettingsScreen(
                        settings = settings,
                        entryCount = entries.size,
                        onUpdate = viewModel::updateSettings,
                        onExport = { navigate(Screen.Export) },
                        onImport = { navigate(Screen.Import) },
                        onReset = { confirmReset = true },
                        onClearTags = {
                            viewModel.updateSettings { it.copy(knownTags = emptyList()) }
                            toast("Tag history cleared")
                        },
                        onResetAppearance = {
                            viewModel.updateSettings {
                                it.copy(
                                    accent = com.omnidex.app.ui.theme.AccentPalette.BLUE.key,
                                    surfaceTransparency = 0.22f,
                                    navTransparency = 0.28f,
                                    confirmExit = true,
                                    wallpaper = "default",
                                    wallpaperDim = 0.18f,
                                    progressiveBlur = true,
                                    reduceEffects = false,
                                    cornerScale = 1.5f,
                                    uiScale = 0.9f,
                                    animationScale = 1f,
                                    compactRows = false,
                                    showUsedByIcon = true,
                                    font = "system"
                                )
                            }
                            toast("Appearance reset")
                        },
                        onTestBiometrics = { promptBiometric(settings, force = true) },
                        onRepairBiometrics = { toast(viewModel.repairBiometric()) },
                        onOpenHealth = { navigate(Screen.Health) },
                        onOpenMesh = { navigate(Screen.Mesh) },
                        onOpenCanary = { navigate(Screen.CanaryEvents) },
                        canaryCount = entries.count { it.isCanary },
                        onCreateCanary = { type, label ->
                            val created = viewModel.createCanary(type, label)
                            if (created == null) toast("Canary tripwires are disabled") else toast("Canary created")
                        },
                        bottomBar = bottomBar,
                        onBack = { backTo(Screen.Vault) }
                    )

                    is Screen.Add -> AddEditScreen(
                        existing = null,
                        initialBrandId = current.brandId,
                        initialType = current.typeKey,
                        knownTags = settings.knownTags,
                        allEntries = entries,
                        onSave = { entry, secret, extras ->
                            viewModel.saveEntry(entry, secret, extras)
                            resetTo(Screen.Vault, animateBack = true)
                            toast(
                                when (com.omnidex.app.domain.VerificationStatus.from(entry.verificationStatus)) {
                                    com.omnidex.app.domain.VerificationStatus.VERIFIED -> "Saved · verified"
                                    com.omnidex.app.domain.VerificationStatus.OVERRIDDEN -> "Saved · manually approved"
                                    else -> "Saved to vault"
                                }
                            )
                        },
                        onCancel = { backTo(Screen.Vault) },
                        onOpenUrl = { handleOpen(it) },
                        onVerify = { candidate, secret, extras ->
                            viewModel.verifyEntry(candidate, secret, extras)
                        }
                    )

                    is Screen.Edit -> {
                        val entry = entries.firstOrNull { it.id == current.id }
                        if (entry == null) {
                            LaunchedEffect(current.id) { resetTo(Screen.Vault, animateBack = true) }
                        } else {
                            AddEditScreen(
                                existing = entry,
                                knownTags = settings.knownTags,
                                allEntries = entries,
                                existingExtras = remember(entry.id) { viewModel.extrasOf(entry) },
                                existingPlainSecret = remember(entry.id, entry.secret) {
                                    // Only non-secret types are prefilled; secret values stay
                                    // masked and are kept untouched unless the user types a new one.
                                    if (com.omnidex.app.domain.EntryType.from(entry.type).isSecret) {
                                        ""
                                    } else {
                                        val decision = viewModel.evaluatePolicy(entry)
                                        val biometric = AccessPolicyEngine.RequiredAction.AUTHENTICATE_BIOMETRIC in
                                            decision.requiredActions
                                        if (!decision.allow || biometric) "" else viewModel.decrypt(entry.secret, entry.id)
                                    }
                                },
                                onSave = { updated, secret, extras ->
                                    viewModel.saveEntry(updated, secret, extras)
                                    if (!goBack()) resetTo(Screen.Detail(updated.id), animateBack = true)
                                    toast("Changes saved")
                                },
                                onOpenUrl = { handleOpen(it) },
                                onVerify = { candidate, secret, extras ->
                                    viewModel.verifyEntry(candidate, secret, extras)
                                },
                                onCancel = { backTo(Screen.Detail(entry.id)) },
                                onDelete = {
                                    viewModel.deleteEntry(entry.id)
                                    backTo(Screen.Vault)
                                    toast("Deleted")
                                }
                            )
                        }
                    }

                    is Screen.Detail -> {
                        val entry = entries.firstOrNull { it.id == current.id }
                        if (entry == null) {
                            LaunchedEffect(current.id) { resetTo(Screen.Vault, animateBack = true) }
                        } else {
                            val decision = remember(entry.id, entry.policy, settings.policyEngineEnabled, settings.allowScreenshots) {
                                viewModel.evaluatePolicy(entry)
                            }
                            val requiresBiometric =
                                AccessPolicyEngine.RequiredAction.AUTHENTICATE_BIOMETRIC in decision.requiredActions
                            EntryDetailScreen(
                                entry = entry,
                                secretPlain = { viewModel.decrypt(entry.secret, entry.id) },
                                onBack = { backTo(Screen.Vault) },
                                onEdit = { navigate(Screen.Edit(entry.id)) },
                                startRevealed = current.reveal,
                                onCopy = { copyEntry(entry) },
                                onToggleFavorite = { viewModel.toggleFavorite(entry.id) },
                                onDelete = {
                                    viewModel.deleteEntry(entry.id)
                                    backTo(Screen.Vault)
                                    toast("Deleted")
                                },
                                onOpenCreateKey = {
                                    val url = entry.generateUrl.ifBlank {
                                        com.omnidex.app.ui.brand.BrandCatalog.by(entry.brandId)?.consoleUrl.orEmpty()
                                    }
                                    if (url.isBlank()) {
                                        toast("No create-key page saved for this provider")
                                    } else {
                                        handleOpen(url)
                                    }
                                },
                                extras = remember(entry.id) { viewModel.extrasOf(entry) },
                                onOpenUrl = { handleOpen(it) },
                                isComposerEnabled = settings.composerEnabled,
                                requiresBiometric = requiresBiometric,
                                policyDeniedReason = decision.reason.takeIf { !decision.allow },
                                onAuthenticate = { action -> promptPolicyBiometric(action) },
                                onOpenHistory = { navigate(Screen.History(entry.id)) },
                                onOpenComposite = { navigate(Screen.Composite(entry.id)) },
                                onRecheck = {
                                    viewModel.verifyEntry(
                                        entry,
                                        "",
                                        viewModel.extrasOf(entry),
                                        policyAuthorized = true
                                    )
                                },
                                onPersistVerification = { report ->
                                    viewModel.applyVerification(entry.id, report)
                                },
                                onOverride = { note ->
                                    viewModel.overrideVerification(entry.id, note)
                                    toast("Marked as manually approved")
                                }
                            )
                        }
                    }

                    Screen.Export -> {
                        ExportScreen(
                            vaultJson = { viewModel.exportAll() },
                            onBack = { backTo(Screen.Settings) }
                        )
                    }

                    Screen.Import -> ImportScreen(
                        onBack = { backTo(Screen.Settings) },
                        onImport = { payload, passphrase ->
                            val decrypted = ExportManager.import(payload.trim(), passphrase)
                            if (decrypted == null) "Wrong passphrase or damaged payload"
                            else viewModel.importFromJson(decrypted)
                        }
                    )

                    Screen.Health -> HealthReportScreen(
                        entries = entries,
                        onBack = { backTo(Screen.Settings) },
                        onEntryClick = { entry -> navigate(Screen.Detail(entry.id)) },
                        settings = settings,
                        onScanNow = {
                            authScope.launch {
                                val count = viewModel.refreshLint()
                                toast("$count credentials scanned")
                            }
                        },
                        onDismiss = { entryId, ruleId ->
                            viewModel.updateSettings {
                                it.copy(dismissedLintFlags = it.dismissedLintFlags + "$entryId:$ruleId")
                            }
                        }
                    )

                    Screen.Mesh -> MeshScreen(
                        entries = entries,
                        onBack = { backTo(Screen.Vault) },
                        onEntryClick = { id -> navigate(Screen.Detail(id)) }
                    )

                    Screen.CanaryEvents -> CanaryEventScreen(
                        onBack = { backTo(Screen.Settings) }
                    )

                    is Screen.History -> HistoryScreen(
                        entry = entries.firstOrNull { it.id == current.entryId },
                        onBack = { backTo(Screen.Detail(current.entryId)) },
                        onRollback = { point ->
                            val target = entries.firstOrNull { it.id == current.entryId }
                            val restore = {
                                if (viewModel.rollbackToHistory(current.entryId, point)) {
                                    toast("Version restored")
                                } else {
                                    toast("Could not restore that version")
                                }
                            }
                            if (target == null) {
                                toast("Entry not found")
                            } else {
                                val decision = viewModel.evaluatePolicy(target)
                                when {
                                    !decision.allow ->
                                        toast(decision.reason.ifBlank { "Access denied by policy" })
                                    AccessPolicyEngine.RequiredAction.AUTHENTICATE_BIOMETRIC in
                                        decision.requiredActions -> promptPolicyBiometric(restore)
                                    else -> restore()
                                }
                            }
                        }
                    )

                    is Screen.Composite -> {
                        val composite = entries.firstOrNull { it.id == current.entryId }
                        CompositeDetailScreen(
                            entry = composite,
                            onBack = { composite?.let { backTo(Screen.Detail(it.id)) } ?: backTo(Screen.Vault) },
                            allEntries = entries,
                            onGenerate = {
                                if (composite == null) {
                                    toast("Composite not found")
                                } else {
                                    val compositeEntry = composite
                                    val result = viewModel.generateComposite(compositeEntry)
                                    when {
                                        result == null -> toast("Synthetic Composer is disabled")
                                        result.output.isBlank() -> toast("Add a template first")
                                        result.missing.isNotEmpty() ->
                                            toast("Missing ${result.missing.size} binding(s): ${result.missing.first()}")
                                        else -> {
                                            val generated = result.output
                                            val decision = viewModel.evaluatePolicy(compositeEntry)
                                            val copy = {
                                                val error = viewModel.copyText(compositeEntry.id, generated, compositeEntry.title)
                                                toast(error ?: "Generated artifact copied")
                                            }
                                            when {
                                                !decision.allow ->
                                                    toast(decision.reason.ifBlank { "Access denied by policy" })
                                                AccessPolicyEngine.RequiredAction.AUTHENTICATE_BIOMETRIC in
                                                    decision.requiredActions -> promptPolicyBiometric(copy)
                                                else -> copy()
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                }

                webUrl?.let { url ->
                    WebOverlay(url = url, onClose = { webUrl = null })
                }

                UndoBanner(
                    title = deletedEntry?.let { it.entry.title.ifBlank { "Untitled" } },
                    onUndo = {
                        if (viewModel.undoDelete()) toast("Restored")
                    },
                    onDismiss = { viewModel.dismissUndo() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 96.dp)
                )
                }
            }
        }

        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = { showExitConfirm = false },
                title = { Text("Leave OmniDex?") },
                text = { Text("The vault will lock and this screen closes. You can turn this prompt off in Settings → Interaction.") },
                confirmButton = {
                    TextButton(onClick = {
                        showExitConfirm = false
                        viewModel.lock()
                        finish()
                    }) { Text("Exit") }
                },
                dismissButton = {
                    TextButton(onClick = { showExitConfirm = false }) { Text("Stay") }
                }
            )
        }

        if (confirmReset) {
            AlertDialog(
                onDismissRequest = { confirmReset = false },
                title = { Text("Reset the vault?") },
                text = { Text("Every entry, the master key and all vault preferences will be deleted. This cannot be undone.") },
                confirmButton = {
                    TextButton(onClick = {
                        confirmReset = false
                        viewModel.resetVault()
                        resetTo(Screen.Vault)
                    }) { Text("Reset") }
                },
                dismissButton = {
                    TextButton(onClick = { confirmReset = false }) { Text("Cancel") }
                }
            )
        }
    }

    @Composable
    private fun WebOverlay(url: String, onClose: () -> Unit) {
        val saveWebData = OmniDexTheme.settings.saveWebData
        Box(Modifier.fillMaxSize()) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = false
                        settings.domStorageEnabled = saveWebData
                        settings.databaseEnabled = saveWebData
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.allowFileAccessFromFileURLs = false
                        settings.allowUniversalAccessFromFileURLs = false
                        settings.setSupportMultipleWindows(false)
                        settings.setGeolocationEnabled(false)
                        settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        settings.cacheMode = if (saveWebData) {
                            android.webkit.WebSettings.LOAD_DEFAULT
                        } else {
                            android.webkit.WebSettings.LOAD_NO_CACHE
                        }
                        val cookieManager = android.webkit.CookieManager.getInstance()
                        cookieManager.setAcceptCookie(saveWebData)
                        cookieManager.setAcceptThirdPartyCookies(this, false)
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, target: String): Boolean {
                                return !com.omnidex.app.security.WebLinkPolicy.isAllowed(target)
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: android.webkit.WebResourceRequest
                            ): Boolean {
                                return !com.omnidex.app.security.WebLinkPolicy.isAllowed(request.url.toString())
                            }

                            override fun onPageFinished(view: WebView, url: String) {
                                if (saveWebData) {
                                    android.webkit.CookieManager.getInstance().flush()
                                }
                            }
                        }
                        setBackgroundColor(android.graphics.Color.WHITE)
                        loadUrl(url)
                    }
                },
                onRelease = { view ->
                    if (saveWebData) {
                        com.omnidex.app.security.WebDataCleaner.flush()
                    } else {
                        view.clearCache(true)
                        view.clearHistory()
                        view.clearFormData()
                        android.webkit.CookieManager.getInstance().removeAllCookies(null)
                        android.webkit.CookieManager.getInstance().flush()
                        android.webkit.WebStorage.getInstance().deleteAllData()
                    }
                    runCatching { view.destroy() }
                },
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(androidx.compose.ui.graphics.Color.White)
                    .clickable(onClick = onClose)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = androidx.compose.ui.graphics.Color.Black)
                Spacer(Modifier.width(6.dp))
                Text("Close", color = androidx.compose.ui.graphics.Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }

    private val navItems: List<NavItem> = listOf(
        NavItem("vault", "Vault", Icons.Rounded.GridView),
        NavItem("categories", "Groups", Icons.Rounded.Widgets),
        NavItem("insights", "Insights", Icons.Rounded.Insights),
        NavItem("activity", "History", Icons.Rounded.History)
    )
}

sealed interface Screen {
    data object Vault : Screen
    data object Categories : Screen
    data object Settings : Screen
    data object Export : Screen
    data object Import : Screen
    data object Health : Screen
    data object Mesh : Screen
    data object Insights : Screen
    data object Activity : Screen
    data object Providers : Screen
    data class Provider(val brandId: String) : Screen
    data class History(val entryId: Long) : Screen
    data class Composite(val entryId: Long) : Screen
    data object CanaryEvents : Screen
    data class Add(val brandId: String?, val typeKey: String? = null) : Screen
    data class Detail(val id: Long, val reveal: Boolean = false) : Screen
    data class Edit(val id: Long) : Screen
}
