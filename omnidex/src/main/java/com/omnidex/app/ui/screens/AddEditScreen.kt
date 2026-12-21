package com.omnidex.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.domain.AccessPolicy
import com.omnidex.app.domain.AccessPolicyType
import com.omnidex.app.domain.AiCatalog
import com.omnidex.app.domain.CustomLogos
import com.omnidex.app.domain.EntryCategories
import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.VerificationReport
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.domain.PermissionCatalog
import com.omnidex.app.domain.PermissionGrant
import com.omnidex.app.domain.ServiceProfiles
import com.omnidex.app.domain.TypeFields
import com.omnidex.app.domain.ValueKind
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.ui.brand.Brand
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.brand.ProviderGuides
import com.omnidex.app.ui.components.AppAutocompleteField
import com.omnidex.app.ui.components.AppChoice
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.domain.AppCatalog
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.ChipRow
import com.omnidex.app.ui.components.DropdownRow
import com.omnidex.app.ui.components.ErrorLine
import com.omnidex.app.ui.components.ExpressiveSwitch
import com.omnidex.app.ui.components.ExpressiveSegmented
import com.omnidex.app.ui.components.ExpressiveTextField
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.SettingsRow
import com.omnidex.app.ui.screens.TypePillRow
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.motion.shake
import com.omnidex.app.security.CredentialVerifier
import com.omnidex.app.ui.theme.FavoriteGold
import com.omnidex.app.ui.theme.rowShape
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AddEditScreen(
    existing: VaultEntry?,
    initialBrandId: String? = null,
    initialType: String? = null,
    knownTags: List<String> = emptyList(),
    existingExtras: Map<String, String> = emptyMap(),
    existingPlainSecret: String = "",
    allEntries: List<VaultEntry> = emptyList(),
    onSave: (VaultEntry, String?, Map<String, String>) -> Unit,
    onCancel: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onOpenUrl: (String) -> Unit = {},
    onVerify: suspend (VaultEntry, String, Map<String, String>) -> VerificationReport = { candidate, plain, extra ->
        CredentialVerifier.verify(candidate, plain, extra, allowLive = false)
    }
) {
    val colors = OmniDexTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var usedByApps by remember(existing?.id) { mutableStateOf(existing?.usedByApps ?: emptyList()) }
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var brandId by remember(existing?.id) { mutableStateOf(existing?.brandId ?: initialBrandId ?: "") }
    var brandLabel by remember(existing?.id) { mutableStateOf(existing?.brandLabel ?: "") }
    var providerMatchedByTitle by remember(existing?.id) { mutableStateOf(false) }
    var type by remember(existing?.id) {
        mutableStateOf(initialType?.let { EntryType.from(it) } ?: EntryType.from(existing?.type))
    }
    var variant by remember(existing?.id) {
        mutableStateOf(
            existing?.variant
                ?: ServiceProfiles.of(initialBrandId ?: existing?.brandId ?: "", existing?.category ?: EntryCategories.OTHER)
                    .variants.firstOrNull()
                ?: ""
        )
    }
    var account by remember(existing?.id) { mutableStateOf(existing?.account ?: "") }
    var usedBy by remember(existing?.id) { mutableStateOf(existing?.usedBy ?: "") }
    var usedByWebsites by remember(existing?.id) { mutableStateOf(existing?.usedByWebsites ?: "") }
    var endpoint by remember(existing?.id) { mutableStateOf(existing?.endpoint ?: "") }
    var usedByDesktop by remember(existing?.id) { mutableStateOf(existing?.usedByDesktop ?: "") }
    var secret by remember(existing?.id) { mutableStateOf(existingPlainSecret) }
    var noSecret by remember(existing?.id) {
        mutableStateOf(existing?.secretOptional ?: (existing != null && existing.secret.isBlank()))
    }
    var generateUrl by remember(existing?.id) {
        mutableStateOf(existing?.generateUrl ?: BrandCatalog.consoleFor(initialBrandId ?: "") ?: "")
    }
    var docsUrl by remember(existing?.id) { mutableStateOf(existing?.docsUrl ?: "") }
    var usage by remember(existing?.id) { mutableStateOf(existing?.usage ?: "") }
    var category by remember(existing?.id) {
        mutableStateOf(existing?.category ?: BrandCatalog.by(initialBrandId ?: "")?.category ?: EntryCategories.OTHER)
    }
    var environment by remember(existing?.id) { mutableStateOf(existing?.environment ?: "") }
    var tags by remember(existing?.id) { mutableStateOf(existing?.tags ?: emptyList()) }
    var permissions by remember(existing?.id) { mutableStateOf(existing?.permissions ?: emptyList()) }
    var expiresAt by remember(existing?.id) { mutableStateOf(existing?.expiresAt) }
    var favorite by remember(existing?.id) { mutableStateOf(existing?.favorite ?: false) }
    var extras by remember(existing?.id) { mutableStateOf(existingExtras) }
    var contextKind by remember(existing?.id) { mutableStateOf(existing?.contextKind) }
    var projectScope by remember(existing?.id) { mutableStateOf(existing?.projectScope ?: "") }
    var fileNameHint by remember(existing?.id) { mutableStateOf(existing?.fileNameHint ?: "") }
    var isTemplate by remember(existing?.id) { mutableStateOf(existing?.isTemplate ?: false) }
    var burnAfterRead by remember(existing?.id) { mutableStateOf(existing?.burnAfterRead ?: false) }
    var selectedTemplate by remember { mutableStateOf("Blank") }

    // Synthetic Composer
    var compositeTemplate by remember(existing?.id) { mutableStateOf(existing?.compositeTemplate ?: "") }
    var compositeBindings by remember(existing?.id) {
        mutableStateOf(existing?.compositeBindings ?: emptyMap())
    }
    var showBinding by remember { mutableStateOf(false) }
    var bindingName by remember { mutableStateOf("") }
    var bindingEntryId by remember { mutableStateOf<Long?>(null) }

    // Access policies
    val existingPolicies = existing?.policy ?: emptyList()
    var showPolicy by remember { mutableStateOf(false) }
    var policyTime by remember(existing?.id) {
        mutableStateOf(existingPolicies.any { it.type == AccessPolicyType.TIME_WINDOW && it.enabled })
    }
    var policyStart by remember(existing?.id) {
        mutableStateOf(existingPolicies.firstOrNull { it.type == AccessPolicyType.TIME_WINDOW }?.params?.get("startHour") ?: "9")
    }
    var policyEnd by remember(existing?.id) {
        mutableStateOf(existingPolicies.firstOrNull { it.type == AccessPolicyType.TIME_WINDOW }?.params?.get("endHour") ?: "18")
    }
    var policyWeekdays by remember(existing?.id) {
        mutableStateOf(
            existingPolicies.firstOrNull { it.type == AccessPolicyType.TIME_WINDOW }
                ?.params?.get("weekdaysOnly")?.toBoolean() ?: true
        )
    }
    var policyBiometric by remember(existing?.id) {
        mutableStateOf(existingPolicies.any { it.type == AccessPolicyType.REQUIRE_BIOMETRIC && it.enabled })
    }
    var policyCharging by remember(existing?.id) {
        mutableStateOf(existingPolicies.any { it.type == AccessPolicyType.REQUIRE_CHARGING && it.enabled })
    }
    var policyRooted by remember(existing?.id) {
        mutableStateOf(existingPolicies.any { it.type == AccessPolicyType.DENY_IF_ROOTED && it.enabled })
    }
    var policyScreenshot by remember(existing?.id) {
        mutableStateOf(existingPolicies.any { it.type == AccessPolicyType.DENY_IF_SCREEN_CAPTURE && it.enabled })
    }

    var error by remember { mutableStateOf<String?>(null) }
    var pickerOpen by remember { mutableStateOf(existing == null && initialBrandId == null) }
    var showTags by remember { mutableStateOf(false) }
    var showPermissions by remember { mutableStateOf(false) }
    var showDate by remember { mutableStateOf(false) }
    var showHowTo by remember { mutableStateOf(false) }
    var pendingEntry by remember { mutableStateOf<VaultEntry?>(null) }
    var pendingSecret by remember { mutableStateOf<String?>(null) }
    var pendingExtras by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    val selectedBrand = remember(brandId) { BrandCatalog.by(brandId) }
    var query by remember { mutableStateOf("") }

    // "Used by application": the pill doubles as a search box for installed apps.
    var usedByQuery by remember(existing?.id) { mutableStateOf("") }
    var usedByOpen by remember(existing?.id) { mutableStateOf(false) }
    var appChoices by remember { mutableStateOf<List<AppChoice>>(emptyList()) }
    LaunchedEffect(Unit) {
        appChoices = withContext(Dispatchers.IO) {
            AppCatalog.installedApps(context).map { AppChoice(it.packageName, it.label) }
        }
    }
    val usedByChoices = remember(usedByQuery, appChoices) {
        if (usedByQuery.isBlank()) appChoices
        else appChoices.filter {
            it.label.contains(usedByQuery, true) || it.packageName.contains(usedByQuery, true)
        }
    }

    val brands = remember(query) { BrandCatalog.search(query).take(24) }
    val profile = remember(brandId, category) { ServiceProfiles.of(brandId, category) }
    val variants = profile.variants
    // Only offer the entry kinds this service actually issues.
    var showAllTypes by remember(brandId, category, variant) { mutableStateOf(false) }
    val recommendedTypes = remember(brandId, category, variant, existing?.type) {
        val allowed = ServiceProfiles.typesFor(brandId, category, variant)
        val current = existing?.let { EntryType.from(it.type) }
        val forced = initialType?.let { EntryType.from(it) }
        val extras = listOfNotNull(current, forced).filter { it !in allowed }
        if (extras.isEmpty()) allowed else (allowed + extras).distinct()
    }
    val typeOptions = if (showAllTypes) EntryType.editorOrder else recommendedTypes
    LaunchedEffect(typeOptions) {
        if (type !in typeOptions) type = typeOptions.firstOrNull() ?: type
    }
    val extraFields = remember(profile, variant) { profile.fieldsFor(variant) }
    val isNew = existing == null

    // Typing a provider name in the title fills the provider section, so the
    // service is not entered twice. Only new, provider-less entries are matched.
    LaunchedEffect(title) {
        val typed = title.trim()
        if (!isNew || brandId.isNotBlank() || typed.length < 3) return@LaunchedEffect
        val prefixMatches = BrandCatalog.credentialBrands.filter {
            it.name.startsWith(typed, ignoreCase = true)
        }
        val namedMatches = BrandCatalog.credentialBrands.filter {
            typed.startsWith(it.name, ignoreCase = true)
        }
        val match = namedMatches.maxByOrNull { it.name.length } ?: prefixMatches.singleOrNull()
        if (match != null) {
            brandId = match.id
            providerMatchedByTitle = true
            if (category == EntryCategories.OTHER) category = match.category
            val nextVariants = ServiceProfiles.of(match.id, match.category).variants
            variant = nextVariants.firstOrNull() ?: ""
            val allowed = ServiceProfiles.typesFor(match.id, match.category, variant)
            if (type !in allowed) type = allowed.firstOrNull() ?: EntryType.API
            if (generateUrl.isBlank()) generateUrl = match.consoleUrl
            pickerOpen = false
        }
    }

    val logoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { CustomLogos.save(context, uri) }
                if (saved != null) {
                    brandId = saved
                    providerMatchedByTitle = false
                }
            }
        }
    }

    AppBackground(
        Modifier.fillMaxSize(),
        tint = selectedBrand?.tint
    ) {
        val credentialLike = type.kind == ValueKind.SECRET ||
            type == EntryType.JSON || type == EntryType.SSH ||
            type == EntryType.COMPOSITE || type == EntryType.LINK
        val secretToggle = type.kind == ValueKind.SECRET ||
            type == EntryType.JSON || type == EntryType.SSH || type == EntryType.COMPOSITE
        val providerMetadata = type == EntryType.TOKEN ||
            type == EntryType.API || type == EntryType.SECRET
        val showsEndpoint = type == EntryType.TOKEN || type == EntryType.API ||
            type == EntryType.SECRET || type == EntryType.JSON ||
            type == EntryType.SSH || type == EntryType.COMPOSITE
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIconButton(Icons.Rounded.ArrowBack, "Back", onCancel)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isNew) "New entry" else "Edit entry",
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (brandId.isNotBlank() && !CustomLogos.isCustom(brandId)) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accentSoft)
                                .clickable { showHowTo = true }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "How to",
                                color = colors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                    }
                    RoundIconButton(
                        icon = Icons.Rounded.Star,
                        contentDescription = "Favourite",
                        onClick = { favorite = !favorite },
                        tint = if (favorite) FavoriteGold else colors.textSecondary
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    TypePillRow(
                        options = typeOptions,
                        selected = type,
                        onSelect = { type = it }
                    )
                    run {
                        val hiddenCount = EntryType.editorOrder.count { it !in recommendedTypes }
                        TextButton(
                            onClick = { showAllTypes = !showAllTypes },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                if (showAllTypes) "Show recommended types"
                                else "Show all types${if (hiddenCount > 0) " (+$hiddenCount)" else ""}",
                                color = colors.accent,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            if (type == EntryType.CONTEXT || type == EntryType.PROMPT || type == EntryType.SKILL || type == EntryType.COMMAND) {
                item {
                    ExpressiveTextField(
                        value = projectScope,
                        onValueChange = { projectScope = it },
                        label = "Project or scope (optional)",
                        placeholder = "e.g. billing-service, mobile-app, research"
                    )
                }
                item {
                    val templates = listOf("Blank", "AGENTS.md", "CLAUDE.md", "GEMINI.md", "CURSOR RULES", "Custom Command", "Agent Skill", "System Prompt", "User Prompt")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Context template", color = colors.textSecondary, fontSize = 12.sp)
                        ChipRow(
                            options = templates,
                            selected = selectedTemplate,
                            label = { it },
                            onSelect = { choice ->
                                selectedTemplate = choice
                                when (choice) {
                                    "Blank" -> {
                                        fileNameHint = ""
                                        contextKind = null
                                        isTemplate = false
                                    }
                                    "AGENTS.md", "CLAUDE.md", "GEMINI.md", "CURSOR RULES" -> {
                                        fileNameHint = choice
                                        contextKind = "instructions"
                                        isTemplate = true
                                    }
                                    "Agent Skill" -> {
                                        contextKind = "skill"
                                        isTemplate = true
                                    }
                                    "System Prompt", "User Prompt" -> {
                                        contextKind = "prompt"
                                        isTemplate = true
                                    }
                                    "Custom Command" -> {
                                        contextKind = "command"
                                        isTemplate = false
                                    }
                                }
                            }
                        )
                        Text(
                            if (fileNameHint.isBlank()) "Pick a starting shape, then write the content below."
                            else "Saved as $fileNameHint · ${contextKind ?: "context"}",
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            item {
                ExpressiveTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    placeholder = "e.g. GitHub deploy token"
                )
            }

            item {
                Column {
                    Text(
                        "Provider",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                    )
                    val catalogBrand = BrandCatalog.by(brandId)
                    val customLogo = CustomLogos.isCustom(brandId)
                    val providerName = catalogBrand?.name
                        ?: brandLabel.ifBlank { if (customLogo) "Custom logo" else "No provider" }
                    SettingsRow(
                        leading = { BrandTile(brandId, providerName, size = 34.dp) },
                        title = providerName,
                        supporting = when {
                            customLogo -> if (providerMatchedByTitle) "Custom logo · matched from title"
                                else "Custom logo · your own image"
                            catalogBrand?.category != null -> if (providerMatchedByTitle) {
                                "${catalogBrand.category} · matched from title"
                            } else {
                                catalogBrand.category
                            }
                            else -> "Provider details hidden for this entry"
                        },
                        trailing = {
                            Text(
                                if (pickerOpen) "Close" else "Change",
                                color = colors.accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        onClick = { pickerOpen = !pickerOpen }
                    )
                    if (pickerOpen) {
                        Spacer(Modifier.height(10.dp))
                        ExpressiveTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = "Search 50+ providers",
                            minHeight = 48
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                Column(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clip(rowShape(1f))
                                        .background(
                                            if (brandId.isBlank() || CustomLogos.isCustom(brandId)) colors.accentSoft
                                            else colors.row
                                        )
                                        .clickable {
                                            brandId = ""
                                            providerMatchedByTitle = false
                                        }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    BrandTile("", "None", size = 34.dp)
                                    Spacer(Modifier.height(6.dp))
                                    Text("No provider", color = colors.textSecondary, fontSize = 10.sp)
                                }
                            }
                            item {
                                val customLogo = CustomLogos.isCustom(brandId)
                                Column(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .clip(rowShape(1f))
                                        .background(if (customLogo) colors.accentSoft else colors.row)
                                        .clickable { logoLauncher.launch("image/*") }
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    if (customLogo) {
                                        BrandTile(brandId, brandLabel.ifBlank { "Custom" }, size = 34.dp)
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.rowInset),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = colors.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        if (customLogo) "Change logo" else "Own logo",
                                        color = colors.textSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            items(brands, key = { it.id }) { brand ->
                                BrandPickerTile(
                                    brand = brand,
                                    selected = brand.id == brandId,
                                    onClick = {
                                        brandId = brand.id
                                        brandLabel = ""
                                        providerMatchedByTitle = false
                                        if (title.isBlank()) title = brand.name
                                        if (generateUrl.isBlank()) generateUrl = brand.consoleUrl
                                        if (category == EntryCategories.OTHER) category = brand.category
                                        val nextVariants = ServiceProfiles.of(brand.id, brand.category).variants
                                        variant = nextVariants.firstOrNull() ?: ""
                                        val allowed = ServiceProfiles.typesFor(brand.id, brand.category, variant)
                                        if (type !in allowed) type = allowed.firstOrNull() ?: EntryType.API
                                        pickerOpen = false
                                    }
                                )
                            }
                        }
                        if (CustomLogos.isCustom(brandId)) {
                            Spacer(Modifier.height(10.dp))
                            ExpressiveTextField(
                                value = brandLabel,
                                onValueChange = { brandLabel = it },
                                label = "Provider name",
                                placeholder = "e.g. Home Assistant",
                                minHeight = 48
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Text(
                                    text = "Remove logo",
                                    color = colors.error,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            CustomLogos.delete(context, brandId)
                                            brandId = ""
                                            brandLabel = ""
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            val typeFields = TypeFields.forType(type)
            if (typeFields.isNotEmpty()) {
                item {
                    Column {
                        Text(
                            "${type.label} details",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        for (field in typeFields) {
                            ExpressiveTextField(
                                value = extras[field.key] ?: "",
                                onValueChange = { value ->
                                    extras = if (value.isBlank()) extras - field.key else extras + (field.key to value)
                                },
                                label = field.label,
                                placeholder = field.placeholder,
                                isSecret = field.secret
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (brandId.isNotBlank() && variants.isNotEmpty()) {
                item {
                    Column {
                        Text(
                            "Token type · ${BrandCatalog.by(brandId)?.name ?: brandLabel.ifBlank { "custom" }}",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                        )
                        ExpressiveSegmented(
                            options = variants,
                            selected = variant.ifBlank { variants.first() },
                            label = { it },
                            onSelect = { chosen ->
                                variant = chosen
                                if (chosen == "OAuth app") {
                                    if (type == EntryType.TOKEN) type = EntryType.SECRET
                                }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            profile.hintFor(variant) ?: "Choose how this credential is issued.",
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }

            if (brandId.isNotBlank() && extraFields.isNotEmpty()) {
                item {
                    Column {
                        Text(
                            "Provider fields · ${BrandCatalog.by(brandId)?.name ?: brandLabel.ifBlank { "provider" }}",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                        )
                        for (field in extraFields) {
                            ExpressiveTextField(
                                value = extras[field.key] ?: "",
                                onValueChange = { value ->
                                    extras = if (value.isBlank()) extras - field.key else extras + (field.key to value)
                                },
                                label = field.label,
                                placeholder = field.placeholder,
                                isSecret = field.secret
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (secretToggle) item {
                SettingsRow(
                    title = "No key or token",
                    supporting = "Store this entry without a secret — notes, links or provider details only",
                    trailing = {
                        ExpressiveSwitch(
                            checked = noSecret,
                            onCheckedChange = { value ->
                                noSecret = value
                                if (value) secret = ""
                            }
                        )
                    }
                )
            }

            if (!noSecret || !secretToggle) item {
                ExpressiveTextField(
                    value = secret,
                    onValueChange = { if (it.length < 8000) secret = it },
                    label = type.contentLabel(),
                    placeholder = type.contentHint(
                        editing = existing != null && secret.isBlank(),
                    ),
                    isSecret = type.contentMasked(),
                    monospace = type.contentMonospace(),
                    singleLine = false,
                    minHeight = type.contentMinHeight(),
                    keyboardType = type.contentKeyboard(),
                    trailing = if (type == EntryType.TOKEN || type == EntryType.API) {
                        {
                            val createUrl = generateUrl.ifBlank {
                                BrandCatalog.by(brandId)?.consoleUrl.orEmpty()
                            }
                            if (createUrl.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { onOpenUrl(createUrl) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.OpenInNew,
                                        contentDescription = "Open the provider create page",
                                        tint = colors.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    } else null
                )
            }

            if (providerMetadata && !noSecret) {
                item {
                    ExpressiveTextField(
                        value = generateUrl,
                        onValueChange = { generateUrl = it },
                        label = "Where it was generated",
                        placeholder = "https://console…/api-keys",
                        keyboardType = KeyboardType.Uri
                    )
                }

                item {
                    ExpressiveTextField(
                        value = docsUrl,
                        onValueChange = { docsUrl = it },
                        label = "Documentation (optional)",
                        placeholder = "https://docs…",
                        keyboardType = KeyboardType.Uri
                    )
                }
            }

            if (providerMetadata) item {
                ExpressiveTextField(
                    value = usage,
                    onValueChange = { usage = it },
                    label = "Usage (if provided)",
                    placeholder = "How and where this key is used",
                    singleLine = false,
                    minHeight = 80
                )
            }

            if (credentialLike) item {
                AppAutocompleteField(
                    query = usedByQuery,
                    onQueryChange = {
                        usedByQuery = it
                        usedByOpen = true
                    },
                    choices = usedByChoices,
                    selected = usedByApps,
                    onToggle = { pkg ->
                        usedByApps = if (pkg in usedByApps) usedByApps - pkg else usedByApps + pkg
                    },
                    expanded = usedByOpen,
                    pillText = usedBy.ifBlank { "Used by Android app" },
                    onPillClick = { usedByOpen = !usedByOpen },
                    leading = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(18.dp)) },
                    trailing = {
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }

            if (credentialLike) item {
                ExpressiveTextField(
                    value = usedByWebsites,
                    onValueChange = { usedByWebsites = it },
                    label = "Used by website",
                    placeholder = "https://app.example.com",
                    keyboardType = KeyboardType.Uri
                )
            }

            if (credentialLike) item {
                ExpressiveTextField(
                    value = usedByDesktop,
                    onValueChange = { usedByDesktop = it },
                    label = "Used by desktop application",
                    placeholder = "VS Code, Postman, IntelliJ…"
                )
            }

            if (credentialLike) item {
                ExpressiveTextField(
                    value = account,
                    onValueChange = { account = it },
                    label = "Account / project (optional)",
                    placeholder = "you@example.com or org name"
                )
            }

            if (showsEndpoint) item {
                ExpressiveTextField(
                    value = endpoint,
                    onValueChange = { endpoint = it },
                    label = "Service endpoint",
                    placeholder = "https://api.example.com or self-hosted base URL",
                    keyboardType = KeyboardType.Uri
                )
            }
            item {
                Column {
                    Text(
                        "Category",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                    )
                    ChipRow(
                        options = EntryCategories.ALL,
                        selected = category,
                        label = { it },
                        onSelect = { category = it }
                    )
                }
            }

            if (credentialLike) item {
                DropdownRow(
                    label = "Environment",
                    value = environment.ifBlank { "Not set" },
                    options = listOf("Not set", "Production", "Staging", "Development", "Local"),
                    onSelect = { environment = if (it == "Not set") "" else it }
                )
            }

            if (credentialLike) item {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Expires",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 6.dp).weight(1f)
                        )
                        Text(
                            expirySummary(expiresAt),
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ChipRow(
                        options = expiryChoices.map { it.first },
                        selected = expiryChoices.firstOrNull {
                            it.second > 0 && matchesExpiry(expiresAt, it.second)
                        }?.first ?: if (expiresAt == null) "Never" else "",
                        label = { it },
                        onSelect = { label ->
                            val days = expiryChoices.firstOrNull { it.first == label }?.second ?: 0
                            expiresAt = if (days == 0) null else daysFromNow(days)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SettingsRow(
                        title = "Pick an exact date",
                        supporting = "Opens a calendar",
                        leading = {
                            Icon(
                                Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = { showDate = true }
                    )
                }
            }

            item {
                SettingsRow(
                    title = "Permissions",
                    supporting = when {
                        permissions.isEmpty() -> "None selected · tap to choose"
                        permissions.count { PermissionCatalog.def(brandId, it.name)?.readOnly == true } > 0 ->
                            "${permissions.size} selected · ${permissions.count { PermissionCatalog.def(brandId, it.name)?.readOnly == true }} read-only by provider"
                        else -> "${permissions.size} selected · tap to edit"
                    },
                    leading = {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { showPermissions = true }
                )
            }

            item {
                SettingsRow(
                    title = "Tags",
                    supporting = tags.joinToString(", ").ifBlank { "No tags yet · tap to add" },
                    leading = {
                        Icon(
                            Icons.Rounded.LocalOffer,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { showTags = true }
                )
            }

            if (type.isSecret) {
                item {
                    SettingsRow(
                        title = "Burn after reading",
                        supporting = if (burnAfterRead) "Destroyed on first reveal or copy" else "Keep in vault until deleted",
                        leading = {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = null,
                                tint = if (burnAfterRead) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        onClick = { burnAfterRead = !burnAfterRead }
                    )
                }
            }

            if (type == EntryType.COMPOSITE) {
                item {
                    ExpressiveTextField(
                        value = compositeTemplate,
                        onValueChange = { compositeTemplate = it },
                        label = "Composite template",
                        placeholder = "{{server.secret}}",
                        singleLine = false,
                        monospace = true,
                        minHeight = 150
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Bindings", color = colors.textSecondary, fontSize = 12.sp)
                        if (compositeBindings.isEmpty()) {
                            Text(
                                "No bindings yet. Add one, then reference it as {{name.secret}}.",
                                color = colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        compositeBindings.forEach { (name, id) ->
                            val source = allEntries.firstOrNull { it.id.toString() == id }
                            SettingsRow(
                                title = name,
                                supporting = (source?.title?.ifBlank { "Entry #$id" } ?: "Missing entry #$id") +
                                    " · tap to remove",
                                onClick = { compositeBindings = compositeBindings - name }
                            )
                        }
                        SettingsRow(
                            title = "Add binding",
                            supporting = "Map a template name to a vault entry",
                            onClick = {
                                bindingName = ""
                                bindingEntryId = null
                                showBinding = true
                            }
                        )
                    }
                }
            }

            item {
                val count = listOf(
                    policyTime, policyBiometric, policyCharging, policyRooted, policyScreenshot
                ).count { it }
                SettingsRow(
                    title = "Access policies",
                    supporting = if (count == 0) "No extra gates · tap to add" else "$count active",
                    leading = {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (count == 0) colors.textSecondary else colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = { showPolicy = true }
                )
            }

            item {
                Box(Modifier.shake(error)) {
                    ErrorLine(error)
                }
                Spacer(Modifier.height(6.dp))
                PrimaryButton(
                    label = if (isNew) "Save to vault" else "Save changes",
                    onClick = {
                        val problem = when {
                            title.isBlank() -> "Give the entry a title"
                            type == EntryType.COMPOSITE && compositeTemplate.isBlank() ->
                                "Add a composite template"
                            type == EntryType.JSON && secret.isNotBlank() && !isValidJson(secret) ->
                                "That JSON does not parse"
                            else -> null
                        }
                        error = problem
                        if (problem == null) {
                            val policies = buildList {
                                if (policyTime) add(
                                    AccessPolicy(
                                        type = AccessPolicyType.TIME_WINDOW,
                                        params = mapOf(
                                            "startHour" to (policyStart.toIntOrNull()?.toString() ?: "9"),
                                            "endHour" to (policyEnd.toIntOrNull()?.toString() ?: "18"),
                                            "weekdaysOnly" to policyWeekdays.toString()
                                        )
                                    )
                                )
                                if (policyBiometric) add(AccessPolicy(type = AccessPolicyType.REQUIRE_BIOMETRIC))
                                if (policyCharging) add(AccessPolicy(type = AccessPolicyType.REQUIRE_CHARGING))
                                if (policyRooted) add(AccessPolicy(type = AccessPolicyType.DENY_IF_ROOTED))
                                if (policyScreenshot) add(AccessPolicy(type = AccessPolicyType.DENY_IF_SCREEN_CAPTURE))
                            }
                            val entry = (existing ?: VaultEntry()).copy(
                                title = title.trim(),
                                brandId = brandId,
                                brandLabel = brandLabel.trim(),
                                variant = variant,
                                type = type.key,
                                account = account.trim(),
                                usedBy = usedBy.trim(),
                                usedByApps = usedByApps,
                                usedByWebsites = usedByWebsites.trim(),
                                usedByDesktop = usedByDesktop.trim(),
                                endpoint = endpoint.trim(),
                                generateUrl = generateUrl.trim(),
                                docsUrl = docsUrl.trim(),
                                usage = usage.trim(),
                                category = category,
                                tags = tags,
                                permissions = permissions,
                                environment = environment,
                                expiresAt = expiresAt,
                                favorite = favorite,
                                updatedAt = System.currentTimeMillis(),
                                contextKind = contextKind,
                                projectScope = projectScope.takeIf { it.isNotBlank() },
                                fileNameHint = fileNameHint.takeIf { it.isNotBlank() },
                                isTemplate = isTemplate,
                                burnAfterRead = burnAfterRead,
                                secretOptional = noSecret && secretToggle,
                                policy = policies,
                                compositeTemplate = if (type == EntryType.COMPOSITE) compositeTemplate else "",
                                compositeBindings = if (type == EntryType.COMPOSITE) compositeBindings else emptyMap()
                            )
                            pendingEntry = entry
                            pendingSecret = if (noSecret) "" else secret.takeIf { it.isNotBlank() }
                            pendingExtras = extras.filterValues { it.isNotBlank() }
                        }
                    }
                )
                Spacer(Modifier.height(10.dp))
                if (onDelete != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(colors.row)
                            .clickable(onClick = onDelete),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Delete entry", color = colors.textSecondary, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    if (showHowTo && brandId.isNotBlank() && !CustomLogos.isCustom(brandId)) {
        ProviderGuideSheet(
            brandId = brandId,
            onDismiss = { showHowTo = false },
            onOpenUrl = { url ->
                showHowTo = false
                onOpenUrl(url)
            }
        )
    }

    pendingEntry?.let { candidate ->
        VerifySaveDialog(
            entry = candidate,
            secret = pendingSecret.orEmpty(),
            extras = pendingExtras,
            onlineChecksEnabled = OmniDexTheme.settings.allowOnlineChecks,
            onVerify = onVerify,
            onSave = { status, note ->
                // Only invalidate an existing green check when the checked
                // material changed; a title-only edit keeps it.
                val previous = existing
                val credentialUnchanged = previous != null &&
                    pendingSecret == null &&
                    candidate.brandId == previous.brandId &&
                    candidate.variant == previous.variant &&
                    candidate.type == previous.type &&
                    candidate.account == previous.account &&
                    candidate.category == previous.category &&
                    candidate.expiresAt == previous.expiresAt &&
                    pendingExtras == existingExtras
                val finalStatus = if (status == VerificationStatus.UNVERIFIED && credentialUnchanged) {
                    previous?.verificationStatus ?: status.key
                } else {
                    status.key
                }
                val finalNote = if (status == VerificationStatus.UNVERIFIED && credentialUnchanged) {
                    previous?.verificationNote.orEmpty()
                } else note
                val verifiedAt = when {
                    finalStatus == VerificationStatus.UNVERIFIED.key -> 0L
                    status == VerificationStatus.UNVERIFIED && credentialUnchanged -> previous?.verifiedAt ?: 0L
                    else -> System.currentTimeMillis()
                }
                onSave(
                    candidate.copy(
                        verificationStatus = finalStatus,
                        verifiedAt = verifiedAt,
                        verificationNote = finalNote
                    ),
                    pendingSecret,
                    pendingExtras
                )
                pendingEntry = null
            },
            onDismiss = { pendingEntry = null }
        )
    }

    if (showTags) {
        TagsSheet(
            current = tags,
            known = (knownTags + tags).distinct(),
            onDismiss = { showTags = false },
            onChange = { tags = it }
        )
    }
    if (showPermissions) {
        PermissionsSheet(
            brandId = brandId,
            grants = permissions,
            onDismiss = { showPermissions = false },
            onChange = { permissions = it }
        )
    }
    if (showDate) {
        ExpiryPickerDialog(
            initial = expiresAt,
            onDismiss = { showDate = false },
            onPick = { expiresAt = it }
        )
    }
    if (showBinding) {
        AlertDialog(
            onDismissRequest = { showBinding = false },
            title = { Text("Add binding") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveTextField(
                        value = bindingName,
                        onValueChange = { bindingName = it.filter { c -> c.isLetterOrDigit() || c == '_' } },
                        label = "Template name",
                        placeholder = "server"
                    )
                    Text("Choose an entry", color = colors.textSecondary, fontSize = 12.sp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val candidates = allEntries.filter { it.typeValue != EntryType.COMPOSITE }
                        if (candidates.isEmpty()) {
                            Text("No other entries yet.", color = colors.textSecondary, fontSize = 12.sp)
                        }
                        candidates.forEach { candidate ->
                            val selected = bindingEntryId == candidate.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(rowShape(OmniDexTheme.settings.cornerScale))
                                    .background(if (selected) colors.accentSoft else colors.row)
                                    .clickable { bindingEntryId = candidate.id }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    candidate.title.ifBlank { "Entry #${candidate.id}" },
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("#${candidate.id}", color = colors.textSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = bindingName.isNotBlank() && bindingEntryId != null,
                    onClick = {
                        val id = bindingEntryId
                        if (id != null) {
                            compositeBindings = compositeBindings + (bindingName.trim() to id.toString())
                            showBinding = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showBinding = false }) { Text("Cancel") }
            },
            containerColor = colors.rowStrong
        )
    }
    if (showPolicy) {
        AlertDialog(
            onDismissRequest = { showPolicy = false },
            title = { Text("Access policies") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PolicyToggle("Business-hours window", policyTime) { policyTime = it }
                    if (policyTime) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressiveTextField(
                                value = policyStart,
                                onValueChange = { policyStart = it.filter(Char::isDigit) },
                                label = "Start hour",
                                modifier = Modifier.weight(1f),
                                keyboardType = KeyboardType.Number
                            )
                            ExpressiveTextField(
                                value = policyEnd,
                                onValueChange = { policyEnd = it.filter(Char::isDigit) },
                                label = "End hour",
                                modifier = Modifier.weight(1f),
                                keyboardType = KeyboardType.Number
                            )
                        }
                        PolicyToggle("Weekdays only", policyWeekdays) { policyWeekdays = it }
                    }
                    PolicyToggle("Require biometric confirmation", policyBiometric) { policyBiometric = it }
                    PolicyToggle("Only while charging", policyCharging) { policyCharging = it }
                    PolicyToggle("Refuse on rooted devices", policyRooted) { policyRooted = it }
                    PolicyToggle("Refuse while screenshots are allowed", policyScreenshot) { policyScreenshot = it }
                    Text(
                        "Policies are enforced when revealing or copying. Time windows use the device clock.",
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPolicy = false }) { Text("Done") }
            },
            containerColor = colors.rowStrong
        )
    }
}

@Composable
private fun PolicyToggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape(OmniDexTheme.settings.cornerScale))
            .clickable { onChange(!checked) }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = colors.textPrimary, fontSize = 13.sp, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun BrandPickerTile(brand: Brand, selected: Boolean, onClick: () -> Unit) {
    val colors = OmniDexTheme.colors
    val shape = rowShape(1f)
    Column(
        modifier = Modifier
            .width(74.dp)
            .clip(shape)
            .background(if (selected) colors.accentSoft else colors.row)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandTile(brand.id, brand.name, size = 34.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            brand.name,
            color = if (selected) colors.accent else colors.textSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun typeIcon(type: EntryType) = when (type) {
    EntryType.TOKEN -> Icons.Rounded.Key
    EntryType.API -> Icons.Rounded.Code
    EntryType.JSON -> Icons.Rounded.Code
    EntryType.LINK -> Icons.Rounded.Link
    EntryType.SECRET -> Icons.Rounded.Key
    EntryType.TEXT -> Icons.Rounded.Edit
    EntryType.MODULE -> Icons.Rounded.LocalOffer
    EntryType.ADB -> Icons.Rounded.PhoneAndroid
    EntryType.SSH -> Icons.Rounded.Link
    EntryType.COLOR -> Icons.Rounded.FormatSize
    EntryType.NUMBER -> Icons.Rounded.FormatSize
    EntryType.NOTE -> Icons.Rounded.ContentCopy
    else -> Icons.Rounded.Info
}

private fun daysFromNow(days: Int): Long =
    Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }.timeInMillis

private fun matchesExpiry(expiresAt: Long?, days: Int): Boolean {
    val target = expiresAt ?: return false
    val diffDays = (target - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)
    return kotlin.math.abs(diffDays - days) <= 1
}

private fun expirySummary(expiresAt: Long?): String {
    if (expiresAt == null) return "Never"
    val date = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(expiresAt))
    return if (expiresAt < System.currentTimeMillis()) "$date · expired" else date
}

private fun isValidJson(value: String): Boolean = runCatching {
    if (value.trimStart().startsWith("[")) org.json.JSONArray(value) else org.json.JSONObject(value)
    true
}.getOrDefault(false)

private val expiryChoices = listOf(
    "Never" to 0,
    "7 days" to 7,
    "30 days" to 30,
    "90 days" to 90,
    "1 year" to 365
)

/** What the value field is called for each entry type. */
private fun EntryType.contentLabel(): String = when (this) {
    EntryType.TOKEN -> "Token"
    EntryType.API -> "API key"
    EntryType.SECRET -> "Secret"
    EntryType.JSON -> "JSON value"
    EntryType.TEXT -> "Text"
    EntryType.NOTE -> "Note"
    EntryType.LINK -> "URL"
    EntryType.MODULE -> "Release URL"
    EntryType.ADB -> "ADB command"
    EntryType.SSH -> "Password or private key"
    EntryType.COLOR -> "Hex colour"
    EntryType.NUMBER -> "Value"
    EntryType.COMPOSITE -> "Generated value"
    EntryType.CONTEXT -> "Context"
    EntryType.PROMPT -> "Prompt"
    EntryType.SKILL -> "Instructions"
    EntryType.COMMAND -> "Command"
}

private fun EntryType.contentHint(editing: Boolean): String = when (this) {
    EntryType.TOKEN -> if (editing) "Leave blank to keep the current token" else "Paste the bearer token or PAT"
    EntryType.API -> if (editing) "Leave blank to keep the current key" else "Paste the API key"
    EntryType.SECRET -> if (editing) "Leave blank to keep the current secret" else "Paste the secret"
    EntryType.JSON -> if (editing) "Leave blank to keep the current JSON value" else "{ \"type\": \"service_account\", … }"
    EntryType.TEXT -> "Any plain text value"
    EntryType.NOTE -> "Write the note, recovery codes, or anything you need to keep"
    EntryType.LINK -> "https://…"
    EntryType.MODULE -> "https://github.com/owner/repo/releases/…"
    EntryType.ADB -> "adb shell pm clear com.example.app"
    EntryType.SSH -> "Password, key passphrase, or the private key block"
    EntryType.COLOR -> "#1B47A6"
    EntryType.NUMBER -> "42"
    EntryType.COMPOSITE -> "The generated value is produced from the template and bindings"
    EntryType.CONTEXT -> "Paste the reference context or file contents"
    EntryType.PROMPT -> "Write the reusable prompt"
    EntryType.SKILL -> "Write the agent instructions or skill"
    EntryType.COMMAND -> "Write the command or runnable recipe"
}

/** Only secrets and generated artifacts are masked; notes, URLs and commands stay readable. */
private fun EntryType.contentMasked(): Boolean =
    kind == ValueKind.SECRET || this == EntryType.COMPOSITE

private fun EntryType.contentMonospace(): Boolean = when (this) {
    EntryType.JSON, EntryType.ADB, EntryType.COMMAND, EntryType.COMPOSITE -> true
    else -> false
}

private fun EntryType.contentMinHeight(): Int = when (this) {
    EntryType.NOTE -> 180
    EntryType.CONTEXT, EntryType.PROMPT, EntryType.SKILL, EntryType.COMMAND -> 140
    EntryType.SSH, EntryType.JSON -> 110
    else -> 96
}

private fun EntryType.contentKeyboard(): KeyboardType = when (this) {
    EntryType.LINK, EntryType.MODULE -> KeyboardType.Uri
    EntryType.NUMBER, EntryType.COLOR -> KeyboardType.Text
    else -> KeyboardType.Text
}
