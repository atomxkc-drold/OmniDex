package com.omnidex.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omnidex.app.data.SwipeAction
import com.omnidex.app.domain.AppCatalog
import com.omnidex.app.domain.EntryType
import com.omnidex.app.domain.Severity
import com.omnidex.app.domain.VaultEntry
import com.omnidex.app.domain.VaultSort
import com.omnidex.app.domain.VerificationStatus
import com.omnidex.app.ui.brand.BrandCatalog
import com.omnidex.app.ui.components.AppBackground
import com.omnidex.app.ui.components.AppIcon
import com.omnidex.app.ui.components.BrandTile
import com.omnidex.app.ui.components.ChipRow
import com.omnidex.app.ui.components.EmptyState
import com.omnidex.app.ui.components.GlassSurface
import com.omnidex.app.ui.components.SearchPill
import com.omnidex.app.ui.components.RoundIconButton
import com.omnidex.app.ui.components.OmniDexWordmark
import com.omnidex.app.ui.components.TagPill
import com.omnidex.app.ui.components.ProjectionBar
import com.omnidex.app.ui.components.SessionSheet
import com.omnidex.app.ui.components.PrimaryButton
import com.omnidex.app.ui.theme.OmniDexTheme
import com.omnidex.app.ui.theme.FavoriteGold
import com.omnidex.app.ui.theme.VerifiedGreen
import com.omnidex.app.ui.theme.rowShape
import com.omnidex.app.ui.motion.tactileClickable
import androidx.compose.animation.togetherWith
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.runtime.LaunchedEffect

private const val FILTER_ALL = "All"
private const val FILTER_CONTEXT = "Context"
private const val FILTER_SESSION = "Session"
private const val FILTER_FAVORITES = "Favourites"
private const val FILTER_RECENT = "Recent"
private const val FILTER_VERIFIED = "Verified"
private const val FILTER_REVIEW = "Needs review"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VaultScreen(
    entries: List<VaultEntry>,
    onOpenEntry: (Long) -> Unit,
    onAdd: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onCopy: (VaultEntry) -> Boolean,
    onDelete: (VaultEntry) -> Unit,
    initialQuery: String = "",
    bottomBar: @Composable () -> Unit,
    projectionEntries: List<VaultEntry> = emptyList(),
    onRefreshProjection: () -> Unit = {},
    onDismissProjection: () -> Unit = {},
    onOpenProjection: (VaultEntry) -> Unit = {},
    showSessionSheet: Boolean = false,
    onShowSessionSheet: (Boolean) -> Unit = {},
    onStartSession: (String, Int, List<Long>, String?) -> Unit = { _, _, _, _ -> },
    activeSessions: List<com.omnidex.app.domain.SessionToken> = emptyList(),
    onInjectSession: (String) -> Unit = {},
    onEndSession: (String) -> Unit = {},
    onPeek: (VaultEntry) -> Unit = {},
    onEditEntry: (VaultEntry) -> Unit = {},
    onOpenConsole: (VaultEntry) -> Unit = {},
    onAddType: (EntryType) -> Unit = { onAdd() },
    onSearchProviders: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var filter by remember { mutableStateOf(FILTER_ALL) }
    // Only the container size lives here; the draggable FAB keeps its own state
    // inside VaultFab so a drag never recomposes the whole list.
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    
    LaunchedEffect(entries.size, filter) {
        onRefreshProjection()
    }

    val filtered = remember(entries, filter, query) {
        entries
            .filter {
                when (filter) {
                    FILTER_ALL -> true
                    FILTER_CONTEXT -> it.isContext
                    FILTER_SESSION -> false
                    FILTER_FAVORITES -> it.favorite
                    FILTER_RECENT -> true
                    FILTER_VERIFIED -> it.verification == VerificationStatus.VERIFIED
                    FILTER_REVIEW -> it.verification == VerificationStatus.FAILED ||
                        it.verification == VerificationStatus.PARTIAL
                    else -> it.type == EntryType.from(filter).key
                }
            }
            .filter {
                it.matches(query) ||
                    (query.isNotBlank() && BrandCatalog.by(it.brandId)?.name?.contains(query, ignoreCase = true) == true)
            }
            .let { visible ->
                if (filter == FILTER_RECENT) VaultSort.recent(visible) else VaultSort.pinned(visible)
            }
    }

    val total = entries.size
    val verified = remember(entries) { entries.count { it.verification == VerificationStatus.VERIFIED } }
    val categoryCount = remember(entries) { entries.map { it.category }.distinct().size }
    val settings = OmniDexTheme.settings
    val colors = OmniDexTheme.colors
    val widthModifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
    val subtitle = when {
        total == 0 -> "Nothing saved yet"
        total == 1 -> "1 item · encrypted locally"
        verified > 0 -> "$total items · $verified verified"
        else -> "$total items · $categoryCount categories"
    }

    AppBackground(
        Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .then(widthModifier)
                .align(Alignment.TopCenter)
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OmniDexWordmark(
                        subtitle = subtitle,
                        modifier = Modifier.weight(1f)
                    )
                    RoundIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings,
                        tint = colors.textSecondary
                    )
                }
            }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    SearchPill(value = query, onValueChange = { query = it })
                    Spacer(Modifier.height(12.dp))
                    ChipRow(
                        options = listOf(
                            FILTER_ALL, FILTER_RECENT, FILTER_CONTEXT, FILTER_SESSION,
                            FILTER_FAVORITES, FILTER_VERIFIED, FILTER_REVIEW
                        ) + EntryType.editorOrder.filterNot { it.isContext }.map { it.label },
                        selected = filter,
                        label = { it },
                        onSelect = { filter = it }
                    )
                }
            }
            if (filter == FILTER_SESSION) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Ephemeral Sessions",
                                    color = colors.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (activeSessions.isEmpty()) {
                                        "Start time-limited credential injection"
                                    } else {
                                        "${activeSessions.size} live · credentials expire automatically"
                                    },
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            PrimaryButton(
                                label = "New",
                                onClick = { onShowSessionSheet(true) },
                                modifier = Modifier.width(96.dp)
                            )
                        }
                    }
                }
                if (activeSessions.isEmpty()) {
                    item {
                        com.omnidex.app.ui.components.NoActiveSessions(
                            onNew = { onShowSessionSheet(true) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                } else {
                    itemsIndexed(activeSessions, key = { _, session -> session.id }) { index, session ->
                        com.omnidex.app.ui.components.ActiveSessionCard(
                            session = session,
                            entries = entries,
                            onInject = { onInjectSession(session.id) },
                            onEnd = { onEndSession(session.id) },
                            index = index,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.Key,
                        title = when {
                            query.isNotBlank() -> "No matches"
                            filter != FILTER_ALL -> "Nothing in this filter"
                            else -> "Your vault is empty"
                        },
                        text = when {
                            query.isNotBlank() -> "Try a shorter word or clear the search."
                            filter == FILTER_FAVORITES -> "Star an entry to pin it in this filter."
                            filter == FILTER_RECENT -> "Copy an entry and it appears here, most recently used first."
                            filter == FILTER_VERIFIED -> "Run Verify before saving an entry and it appears here."
                            filter == FILTER_REVIEW -> "No entries are waiting on a failed or partial check."
                            filter != FILTER_ALL -> "No entries match this filter yet."
                            else -> "Add a token, API key, JSON file or the link where you generate it."
                        },
                        action = when {
                            query.isNotBlank() -> {
                                {
                                    com.omnidex.app.ui.components.SecondaryButton(
                                        label = "Clear search",
                                        onClick = { query = "" }
                                    )
                                }
                            }
                            filter != FILTER_ALL -> {
                                {
                                    com.omnidex.app.ui.components.SecondaryButton(
                                        label = "Show all entries",
                                        onClick = { filter = FILTER_ALL }
                                    )
                                }
                            }
                            else -> {
                                { com.omnidex.app.ui.components.AddPillButton("Add your first item", onAdd) }
                            }
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { entry ->
                    EntryRow(
                        entry = entry,
                        onOpen = { onOpenEntry(entry.id) },
                        onCopy = { onCopy(entry) },
                        onDelete = { onDelete(entry) },
                        onToggleFavorite = { onToggleFavorite(entry.id) },
                        onPeek = { onPeek(entry) },
                        onEdit = { onEditEntry(entry) },
                        onOpenConsole = { onOpenConsole(entry) },
                        modifier = Modifier.animateItemPlacement()
                    )
                }
            }
        }

        if (settings.contextProjectionEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 90.dp)
            ) {
                ProjectionBar(
                    entries = projectionEntries,
                    onCopy = { onCopy(it) },
                    onOpen = { onOpenEntry(it.id) },
                    onDismiss = onDismissProjection
                )
            }
        }
        VaultFab(
            containerSize = containerSize,
            transparency = settings.navTransparency,
            onAddType = onAddType,
            onSearchProviders = onSearchProviders
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(widthModifier)
                .padding(bottom = 18.dp)
        ) { bottomBar() }
    }
    
    if (showSessionSheet) {
        SessionSheet(
            entries = entries,
            onDismiss = { onShowSessionSheet(false) },
            onStartSession = onStartSession
        )
    }
}

/**
 * Draggable add button. All of its position/panel state is local, so dragging it
 * only invalidates this composable instead of the whole vault list.
 */
@Composable
private fun BoxScope.VaultFab(
    containerSize: IntSize,
    transparency: Float,
    onAddType: (EntryType) -> Unit,
    onSearchProviders: () -> Unit
) {
    val colors = OmniDexTheme.colors
    val density = LocalDensity.current
    val fabPx = with(density) { 66.dp.toPx() }
    val fabMargin = with(density) { 16.dp.toPx() }
    var addOpen by remember { mutableStateOf(false) }
    var fabPos by remember { mutableStateOf<Offset?>(null) }
    var panelSize by remember { mutableStateOf(IntSize.Zero) }
    var fabDragged by remember { mutableStateOf(false) }
    val fabDensity = density

    fun clampFab(pos: Offset): Offset {
        val maxX = (containerSize.width - fabPx - fabMargin).coerceAtLeast(fabMargin)
        val maxY = (containerSize.height - fabPx - fabMargin).coerceAtLeast(fabMargin)
        return Offset(pos.x.coerceIn(fabMargin, maxX), pos.y.coerceIn(fabMargin, maxY))
    }

    LaunchedEffect(containerSize) {
        if (containerSize.width > 0 && containerSize.height > 0) {
            val default = Offset(
                containerSize.width - fabPx - fabMargin,
                containerSize.height - with(fabDensity) { 178.dp.toPx() } - fabPx
            )
            fabPos = fabPos?.let { clampFab(it) } ?: default
        }
    }

    val rotation by animateFloatAsState(if (addOpen) 45f else 0f, tween(200), label = "fab-rotate")
    val pos = fabPos ?: return
    val panelW = if (panelSize.width > 0) panelSize.width.toFloat() else with(fabDensity) { 190.dp.toPx() }
    val panelH = if (panelSize.height > 0) panelSize.height.toFloat() else with(fabDensity) { 300.dp.toPx() }
    val openDown = pos.y < containerSize.height / 2f - fabPx
    val panelX = (pos.x + fabPx - panelW)
        .coerceIn(fabMargin, (containerSize.width - panelW - fabMargin).coerceAtLeast(fabMargin))
    val panelY = if (openDown) {
        (pos.y + fabPx + fabMargin)
            .coerceAtMost((containerSize.height - panelH - fabMargin).coerceAtLeast(fabMargin))
    } else {
        (pos.y - panelH - fabMargin)
            .coerceAtLeast(fabMargin)
    }
    if (addOpen) {
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                    indication = null
                ) { addOpen = false }
        )
        Box(
            Modifier
                .offset { IntOffset(panelX.roundToInt(), panelY.roundToInt()) }
                .onSizeChanged { panelSize = it }
        ) {
            GlassSurface(
                cornerRadius = 24.dp,
                transparency = transparency
            ) {
                Column(Modifier.padding(6.dp)) {
                    FabAction("New API key", Icons.Rounded.Code) { addOpen = false; onAddType(EntryType.API) }
                    FabAction("New token", Icons.Rounded.Key) { addOpen = false; onAddType(EntryType.TOKEN) }
                    FabAction("New secret", Icons.Rounded.Lock) { addOpen = false; onAddType(EntryType.SECRET) }
                    FabAction("New note", Icons.Rounded.Description) { addOpen = false; onAddType(EntryType.NOTE) }
                    FabAction("New link", Icons.Rounded.Link) { addOpen = false; onAddType(EntryType.LINK) }
                    FabAction("New AI context", Icons.Rounded.AutoAwesome) { addOpen = false; onAddType(EntryType.CONTEXT) }
                    FabAction("Search providers", Icons.Rounded.Search) { addOpen = false; onSearchProviders() }
                }
            }
        }
    }
    Box(
        Modifier
            .offset { IntOffset(pos.x.roundToInt(), pos.y.roundToInt()) }
            .size(66.dp)
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 33.dp,
            transparency = transparency
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { fabDragged = false },
                            onDrag = { change, amount ->
                                change.consume()
                                fabDragged = true
                                fabPos?.let { current -> fabPos = clampFab(current + amount) }
                            },
                            onDragEnd = { fabDragged = false },
                            onDragCancel = { fabDragged = false }
                        )
                    }
                    .tactileClickable(pressedScale = 0.92f) {
                        if (!fabDragged) addOpen = !addOpen
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = if (addOpen) "Close add menu" else "Add entry (drag to move)",
                    tint = colors.accent,
                    modifier = Modifier.size(30.dp).rotate(rotation)
                )
            }
        }
    }
}

@Composable
private fun EntryRow(
    entry: VaultEntry,
    onOpen: () -> Unit,
    onCopy: () -> Boolean,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPeek: () -> Unit,
    onEdit: () -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = OmniDexTheme.colors
    val settings = OmniDexTheme.settings
    val context = LocalContext.current
    val density = LocalDensity.current
    val threshold = with(density) { 92.dp.toPx() }
    val rightAction = SwipeAction.from(settings.leftSwipe)
    val leftAction = SwipeAction.from(settings.rightSwipe)

    var drag by remember(entry.id) { mutableStateOf(0f) }
    val offset by animateFloatAsState(targetValue = drag, animationSpec = tween(200), label = "row-swipe")

    val brand = BrandCatalog.by(entry.brandId)
    val type = EntryType.from(entry.type)
    val shape = rowShape(settings.cornerScale)
    val glass = settings.progressiveBlur && !settings.reduceEffects
    val compact = settings.compactRows
    val brandTint = colors.accent
    val canaryGlow = if (entry.isCanary) {
        com.omnidex.app.ui.motion.pulseAlpha(settings.reduceEffects, colors.error)
    } else colors.error

    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                offset > 6f && leftAction != SwipeAction.NONE -> SwipeHint(leftAction, alignEnd = false)
                offset < -6f && rightAction != SwipeAction.NONE -> {
                    Spacer(Modifier.weight(1f))
                    SwipeHint(rightAction, alignEnd = true)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offset.roundToInt(), 0) }
                .clip(shape)
                .background(
                    lerp(
                        if (glass) colors.glassRow else colors.row,
                        BrandCatalog.by(entry.brandId)?.tint ?: colors.accent,
                        0.10f
                    )
                )
                .then(if (glass) Modifier.border(1.dp, colors.glassSheen, shape) else Modifier)
                .pointerInput(entry.id, leftAction, rightAction) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                drag > threshold -> performSwipe(leftAction, onCopy, onDelete, onOpen, onPeek, onEdit, onOpenConsole)
                                drag < -threshold -> performSwipe(rightAction, onCopy, onDelete, onOpen, onPeek, onEdit, onOpenConsole)
                            }
                            drag = 0f
                        },
                        onDragCancel = { drag = 0f },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            drag = (drag + amount).coerceIn(-280f, 280f)
                        }
                    )
                }
                .tactileClickable(pressedScale = 0.985f, haptic = false, onClick = onOpen)
                .padding(horizontal = 14.dp, vertical = if (compact) 8.dp else 12.dp)
                .heightIn(min = if (compact) 46.dp else 52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandTile(brandId = entry.brandId, label = entry.title, size = if (compact) 34.dp else 42.dp)
            Spacer(Modifier.width(if (compact) 10.dp else 14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.title.ifBlank { "Untitled" },
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    when (entry.verification) {
                        com.omnidex.app.domain.VerificationStatus.VERIFIED -> {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Verified",
                                tint = VerifiedGreen,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        com.omnidex.app.domain.VerificationStatus.OVERRIDDEN,
                        com.omnidex.app.domain.VerificationStatus.PARTIAL -> {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = "Manually approved or partially checked",
                                tint = colors.warning,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        com.omnidex.app.domain.VerificationStatus.FAILED -> {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = "Verification failed",
                                tint = colors.error,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        else -> Unit
                    }
                    val usedByPackage = entry.usedByApps.firstOrNull()
                    if (settings.showUsedByIcon && usedByPackage != null) {
                        Spacer(Modifier.width(6.dp))
                        val usedByLabel = remember(usedByPackage) {
                            AppCatalog.labelFor(context, usedByPackage)
                        }
                        Box(
                            Modifier.semantics {
                                contentDescription = "Used by $usedByLabel"
                            }
                        ) {
                            AppIcon(packageName = usedByPackage, size = 15.dp)
                        }
                    }
                    val visibleLintFlags = entry.lintFlags.filter {
                        "${entry.id}:${it.ruleId}" !in OmniDexTheme.settings.dismissedLintFlags
                    }
                    if (visibleLintFlags.isNotEmpty()) {
                        val maxSeverity = visibleLintFlags.maxByOrNull { 
                            when (it.severity) { 
                                Severity.CRITICAL -> 2 
                                Severity.WARNING -> 1 
                                Severity.INFO -> 0 
                            }
                        }?.severity
                        val lintColor = when (maxSeverity) {
                            Severity.CRITICAL -> colors.error
                            Severity.WARNING -> colors.warning
                            Severity.INFO -> colors.accent
                            else -> colors.accent
                        }
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = "Issues",
                            tint = lintColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (entry.isCanary) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.BugReport,
                            contentDescription = "Canary tripwire",
                            tint = canaryGlow,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (entry.favorite) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.Star,
                            contentDescription = null,
                            tint = FavoriteGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (entry.isContext) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (entry.burnAfterRead) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (entry.isConsumed) colors.textTertiary else colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                if (!compact) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = listOfNotNull(
                            brand?.name ?: entry.category.takeIf { it.isNotBlank() },
                            type.label,
                            entry.account.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (entry.isConsumed) {
                TagPill("Consumed", color = colors.textTertiary.copy(alpha = 0.18f))
                Spacer(Modifier.width(6.dp))
            } else if (entry.isExpired()) {
                TagPill("Expired", color = colors.accent.copy(alpha = 0.18f))
                Spacer(Modifier.width(6.dp))
            } else if (entry.expiresSoon()) {
                TagPill("Expiring", color = colors.accent.copy(alpha = 0.14f))
                Spacer(Modifier.width(6.dp))
            }
            if (!entry.isConsumed && !entry.secretOptional) {
                CopyButton(onClick = onCopy, tint = brandTint)
            }
        }
    }
}

@Composable
private fun FabAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val colors = OmniDexTheme.colors
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .tactileClickable(pressedScale = 0.96f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(9.dp))
        Text(label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun CopyButton(onClick: () -> Boolean, tint: androidx.compose.ui.graphics.Color) {
    val colors = OmniDexTheme.colors
    val highlight = true
    var copied by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (highlight) colors.rowStrong else colors.row.copy(alpha = 0f))
            .tactileClickable(pressedScale = 0.85f) {
                if (onClick()) {
                    copied = true
                    scope.launch {
                        kotlinx.coroutines.delay(1200)
                        copied = false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.animation.AnimatedContent(
            targetState = copied,
            transitionSpec = {
                (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(120)) +
                    androidx.compose.animation.scaleIn(initialScale = 0.5f)) togetherWith
                    (androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(90)) +
                        androidx.compose.animation.scaleOut(targetScale = 0.6f))
            },
            label = "copy-state"
        ) { done ->
            if (done) {
                com.omnidex.app.ui.motion.AnimatedCheck(
                    visible = true,
                    color = colors.accent,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    Icons.Rounded.ContentCopy,
                    contentDescription = "Copy value",
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun swipeIcon(action: SwipeAction) = when (action) {
    SwipeAction.COPY -> Icons.Rounded.ContentCopy
    SwipeAction.REVEAL -> Icons.Rounded.Visibility
    SwipeAction.DELETE -> Icons.Rounded.Delete
    SwipeAction.EDIT -> Icons.Rounded.Edit
    SwipeAction.OPEN -> Icons.Rounded.OpenInNew
    SwipeAction.NONE -> Icons.Rounded.ContentCopy
}

@Composable
private fun SwipeHint(action: SwipeAction, alignEnd: Boolean) {
    val colors = OmniDexTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignEnd) Arrangement.End else Arrangement.Start
    ) {
        if (!alignEnd) {
            Icon(
                imageVector = swipeIcon(action),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(action.label, color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        if (alignEnd) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = swipeIcon(action),
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun performSwipe(
    action: SwipeAction,
    onCopy: () -> Boolean,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    onPeek: () -> Unit,
    onEdit: () -> Unit,
    onOpenConsole: () -> Unit
) {
    when (action) {
        SwipeAction.COPY -> onCopy()
        SwipeAction.REVEAL -> onPeek()
        SwipeAction.DELETE -> onDelete()
        SwipeAction.OPEN -> onOpenConsole()
        SwipeAction.EDIT -> onEdit()
        SwipeAction.NONE -> Unit
    }
}
