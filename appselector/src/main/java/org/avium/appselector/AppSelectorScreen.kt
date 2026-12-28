/*
 * Copyright (C) 2025-2026 The AviumUI Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.avium.appselector

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import android.util.Log
import android.util.LruCache
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private const val TAG = "AviumAppSelector"
private val SelectorOuterRadius = 20.dp
private val SelectorInnerRadius = 4.dp
private val SelectorPressedOuterRadius = 14.dp
private val SelectorPressedInnerRadius = 10.dp

private enum class SelectorCardPosition {
    Single,
    First,
    Middle,
    Last,
}

private fun selectorCardPositionFor(index: Int, size: Int): SelectorCardPosition = when {
    size <= 1 -> SelectorCardPosition.Single
    index == 0 -> SelectorCardPosition.First
    index == size - 1 -> SelectorCardPosition.Last
    else -> SelectorCardPosition.Middle
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun animatedSelectorCardShape(
    position: SelectorCardPosition,
    pressed: Boolean = false,
): RoundedCornerShape {
    val outer = if (pressed) SelectorPressedOuterRadius else SelectorOuterRadius
    val inner = if (pressed) SelectorPressedInnerRadius else SelectorInnerRadius
    val topTarget = when (position) {
        SelectorCardPosition.Single, SelectorCardPosition.First -> outer
        SelectorCardPosition.Middle, SelectorCardPosition.Last -> inner
    }
    val bottomTarget = when (position) {
        SelectorCardPosition.Single, SelectorCardPosition.Last -> outer
        SelectorCardPosition.First, SelectorCardPosition.Middle -> inner
    }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val topRadius by animateDpAsState(targetValue = topTarget, animationSpec = spec, label = "selectorTopRadius")
    val bottomRadius by animateDpAsState(targetValue = bottomTarget, animationSpec = spec, label = "selectorBottomRadius")
    return RoundedCornerShape(
        topStart = topRadius.coerceAtLeast(0.dp),
        topEnd = topRadius.coerceAtLeast(0.dp),
        bottomStart = bottomRadius.coerceAtLeast(0.dp),
        bottomEnd = bottomRadius.coerceAtLeast(0.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LazyItemScope.animateSelectorItem(modifier: Modifier = Modifier): Modifier {
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    return modifier.animateItem(
        fadeInSpec = fadeSpec,
        placementSpec = placementSpec,
        fadeOutSpec = fadeSpec,
    )
}

/**
 * Standalone MD3 Expressive theme wrapper for callers that don't already provide one.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppSelectorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
    ) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            content()
        }
    }
}

/**
 * Ready-to-use MD3 Expressive modal dialog hosting [AppSelectorScreen] with [AppSelectorStyle.DIALOG].
 */
@Composable
fun AppSelectorDialog(
    config: AppSelectorConfig,
    onDismiss: () -> Unit,
    selectedKeys: List<String> = emptyList(),
    refreshKey: Int = 0,
    onSelectionChanged: (List<String>) -> Unit = {},
    onAppPicked: (SelectableApp) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        AppSelectorScreen(
            config = config.copy(style = AppSelectorStyle.DIALOG),
            selectedKeys = selectedKeys,
            refreshKey = refreshKey,
            onSelectionChanged = onSelectionChanged,
            onAppPicked = onAppPicked,
            onClose = onDismiss,
            modifier = modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 420.dp)
                .fillMaxHeight(0.76f)
                .heightIn(max = 600.dp),
        )
    }
}

/**
 * Universal, self-contained Composable app selector supporting [AppSelectorStyle.FULLSCREEN],
 * [AppSelectorStyle.FLOATING_BLUR], [AppSelectorStyle.DIALOG], and [AppSelectorStyle.EMBEDDED].
 *
 * Automatically loads launchable apps across configured profiles, listens for profile availability
 * changes, and manages Private Space create/unlock/lock flows.
 */
@Composable
fun AppSelectorScreen(
    config: AppSelectorConfig,
    selectedKeys: List<String> = emptyList(),
    blurActive: Boolean = false,
    refreshKey: Int = 0,
    onSelectionChanged: (List<String>) -> Unit = {},
    onAppPicked: (SelectableApp) -> Unit = {},
    onClose: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profiles = remember(config.profiles) {
        config.profiles.ifEmpty { listOf(AppProfileTab.MAIN) }
    }

    val loadedApps = remember { mutableStateListOf<SelectableApp>() }
    var loadedVersion by remember { mutableIntStateOf(0) }
    var resolvedFallbackApps by remember { mutableStateOf<Map<String, SelectableApp>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember(profiles) { mutableStateOf(profiles.first()) }
    var privateSpaceState by remember { mutableStateOf(PrivateSpaceState.NOT_APPLICABLE) }
    var privateSpaceBusy by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    // Authoritative mirror of the selection so rapid consecutive taps before
    // async host updates arrive accumulate cleanly without overwriting earlier taps.
    var effectiveSelectedKeys by remember { mutableStateOf(selectedKeys.distinct()) }
    val lastExternalKeys = remember { mutableStateOf(selectedKeys) }
    val inFlightEmissions = remember { ArrayDeque<List<String>>() }

    LaunchedEffect(selectedKeys, config.behavior) {
        if (selectedKeys != lastExternalKeys.value) {
            lastExternalKeys.value = selectedKeys
            val normalized = selectedKeys.distinct()
            val allowReorder = (config.behavior as? AppSelectionBehavior.MultiSelect)?.allowReorder == true
            val exactEchoIdx = inFlightEmissions.indexOfFirst { it == normalized || it == selectedKeys }
            val unorderedEchoIdx = if (exactEchoIdx >= 0 || allowReorder) {
                exactEchoIdx
            } else {
                val normalizedSet = normalized.toSet()
                inFlightEmissions.indexOfFirst { emitted ->
                    emitted.size == normalized.size && emitted.toSet() == normalizedSet
                }
            }
            if (unorderedEchoIdx >= 0) {
                val isStaleEcho = unorderedEchoIdx < inFlightEmissions.lastIndex
                repeat(unorderedEchoIdx + 1) { inFlightEmissions.removeFirst() }
                if (!isStaleEcho && !allowReorder && normalized != effectiveSelectedKeys) {
                    // Accept caller's canonical ordering once all earlier emissions have caught up.
                    effectiveSelectedKeys = normalized
                }
            } else {
                inFlightEmissions.clear()
                effectiveSelectedKeys = normalized
            }
        } else if (selectedKeys.distinct() == effectiveSelectedKeys && inFlightEmissions.isNotEmpty()) {
            inFlightEmissions.clear()
        }
    }

    val currentConfig by rememberUpdatedState(config)
    val currentOnSelectionChanged by rememberUpdatedState(onSelectionChanged)
    val currentSearchQuery by rememberUpdatedState(searchQuery)

    fun commitSelection(next: List<String>) {
        if (next == effectiveSelectedKeys) return
        effectiveSelectedKeys = next
        if (inFlightEmissions.size >= 32) {
            inFlightEmissions.removeFirst()
        }
        inFlightEmissions.addLast(next)
        currentOnSelectionChanged(next)
    }

    fun refreshPrivateSpace() {
        privateSpaceState = AppSelectorRepository.getPrivateSpaceState(context, activeTab)
    }

    LaunchedEffect(activeTab) {
        refreshPrivateSpace()
    }

    LaunchedEffect(reloadNonce, refreshKey) {
        if (loadedApps.isEmpty()) isLoading = true
        val apps = AppSelectorRepository.getLaunchableApps(context)
        loadedApps.clear()
        loadedApps.addAll(apps)
        loadedVersion++
        val behavior = currentConfig.behavior
        if (behavior is AppSelectionBehavior.MultiSelect && !behavior.matchByPackageName) {
            val snapshot = effectiveSelectedKeys
            val pruned = withContext(Dispatchers.IO) {
                snapshot.filter { AppSelectorRepository.keepSelection(context, it) }
            }
            if (pruned.size != snapshot.size) {
                commitSelection(pruned)
            }
        }
        refreshPrivateSpace()
        isLoading = false
    }

    LaunchedEffect(loadedVersion, effectiveSelectedKeys, config.behavior) {
        val behavior = config.behavior as? AppSelectionBehavior.MultiSelect
        if (behavior == null || behavior.matchByPackageName) {
            if (resolvedFallbackApps.isNotEmpty()) resolvedFallbackApps = emptyMap()
            return@LaunchedEffect
        }
        val knownKeys = loadedApps.mapTo(HashSet(loadedApps.size)) { it.selectionKey }
        val missingKeys = effectiveSelectedKeys.distinct().filter { it !in knownKeys }
        if (missingKeys.isEmpty()) {
            if (resolvedFallbackApps.isNotEmpty()) resolvedFallbackApps = emptyMap()
            return@LaunchedEffect
        }
        val resolved = withContext(Dispatchers.IO) {
            buildMap {
                for (key in missingKeys) {
                    AppSelectorRepository.resolveApp(context, key)?.let { put(key, it) }
                }
            }
        }
        resolvedFallbackApps = resolved
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                refreshPrivateSpace()
                reloadNonce++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_PROFILE_ACCESSIBLE)
            addAction(Intent.ACTION_PROFILE_INACCESSIBLE)
            addAction(Intent.ACTION_PROFILE_ADDED)
            addAction(Intent.ACTION_PROFILE_REMOVED)
            addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
        }
        context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    fun handlePrivateSpaceAction() {
        val currentUser = AppSelectorRepository.findPrivateProfile(context)
        if (currentUser == null) {
            Toast.makeText(
                context,
                R.string.avium_selector_private_space_settings_hint,
                Toast.LENGTH_LONG,
            ).show()
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                        .setPackage("com.android.settings")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }
        if (privateSpaceBusy) return
        val lock = privateSpaceState == PrivateSpaceState.UNLOCKED
        privateSpaceBusy = true
        if (lock) {
            loadedApps.removeAll { it.profileType == UserManager.USER_TYPE_PROFILE_PRIVATE }
            loadedVersion++
        }
        scope.launch {
            try {
                AppSelectorRepository.requestPrivateSpaceLock(context, lock, currentUser)
            } catch (error: SecurityException) {
                Log.e(TAG, "Cannot change private space lock state", error)
                Toast.makeText(
                    context,
                    if (lock) R.string.avium_selector_private_space_lock_failed
                    else R.string.avium_selector_private_space_unlock_failed,
                    Toast.LENGTH_LONG,
                ).show()
            } catch (_: IllegalArgumentException) {
                // Profile removed concurrently; state refreshes below.
            } finally {
                privateSpaceBusy = false
                refreshPrivateSpace()
                reloadNonce++
            }
        }
    }

    val onToggleApp: (SelectableApp, Boolean) -> Unit = remember {
        { app, add ->
            val cfg = currentConfig
            val behavior = cfg.behavior as? AppSelectionBehavior.MultiSelect
            if (behavior != null) {
                val key = if (behavior.matchByPackageName) app.packageName else app.selectionKey
                val current = effectiveSelectedKeys
                if (add) {
                    if (!current.contains(key)) {
                        val max = behavior.maxCount
                        if (max != null && current.size >= max) {
                            val msg = cfg.limitExceededMessage?.invoke(max)
                                ?: context.getString(R.string.avium_selector_limit_toast, max)
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        } else {
                            commitSelection(current + key)
                        }
                    }
                } else if (current.contains(key)) {
                    commitSelection(current.filterNot { it == key })
                }
            }
        }
    }

    val onReorderKeys: (String, String) -> Boolean = remember {
        { fromKey, toKey ->
            val behavior = currentConfig.behavior as? AppSelectionBehavior.MultiSelect
            if (behavior == null || !behavior.allowReorder || currentSearchQuery.isNotBlank()) {
                false
            } else {
                val current = effectiveSelectedKeys
                val fromIdx = current.indexOf(fromKey)
                val toIdx = current.indexOf(toKey)
                if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) {
                    false
                } else {
                    val next = current.toMutableList()
                    val moved = next.removeAt(fromIdx)
                    next.add(toIdx, moved)
                    commitSelection(next)
                    true
                }
            }
        }
    }

    val privateUnavailable = activeTab == AppProfileTab.PRIVATE &&
        (privateSpaceState == PrivateSpaceState.NOT_CREATED ||
            privateSpaceState == PrivateSpaceState.LOCKED ||
            privateSpaceBusy)

    val filteredByProfileAndSearch = remember(
        loadedVersion,
        activeTab,
        searchQuery,
        config.appFilter,
        privateUnavailable,
    ) {
        if (privateUnavailable) {
            emptyList()
        } else {
            val q = searchQuery.trim()
            loadedApps.filter { app ->
                activeTab.matches(app) &&
                    (config.appFilter == null || config.appFilter.invoke(app)) &&
                    (q.isEmpty() ||
                        app.appName.contains(q, ignoreCase = true) ||
                        app.packageName.contains(q, ignoreCase = true) ||
                        app.sortKey.contains(q, ignoreCase = true))
            }
        }
    }

    val selectedInfos = remember(
        loadedVersion,
        resolvedFallbackApps,
        effectiveSelectedKeys,
        activeTab,
        searchQuery,
        config.behavior,
        config.appFilter,
        privateUnavailable,
    ) {
        val behavior = config.behavior as? AppSelectionBehavior.MultiSelect
        if (behavior == null || privateUnavailable) {
            emptyList()
        } else {
            val q = searchQuery.trim()
            val byKey = loadedApps.associateBy {
                if (behavior.matchByPackageName) it.packageName else it.selectionKey
            }
            val list = ArrayList<SelectableApp>()
            val seenSelectionKeys = HashSet<String>()
            for (key in effectiveSelectedKeys.distinct()) {
                val info = if (behavior.matchByPackageName) {
                    loadedApps.firstOrNull { it.packageName == key && activeTab.matches(it) }
                } else {
                    byKey[key] ?: resolvedFallbackApps[key]
                }
                if (info != null &&
                    seenSelectionKeys.add(info.selectionKey) &&
                    activeTab.matches(info) &&
                    (config.appFilter == null || config.appFilter.invoke(info)) &&
                    (q.isEmpty() ||
                        info.appName.contains(q, ignoreCase = true) ||
                        info.packageName.contains(q, ignoreCase = true) ||
                        info.sortKey.contains(q, ignoreCase = true))
                ) {
                    list.add(info)
                }
            }
            list
        }
    }

    val availableApps = remember(filteredByProfileAndSearch, effectiveSelectedKeys, config.behavior) {
        when (val behavior = config.behavior) {
            AppSelectionBehavior.SinglePick -> filteredByProfileAndSearch
            is AppSelectionBehavior.SingleSelect -> {
                if (behavior.matchByPackageName) {
                    filteredByProfileAndSearch
                        .distinctBy { it.packageName }
                        .sortedWith(AppSelectorRepository.appComparator)
                } else {
                    filteredByProfileAndSearch
                }
            }
            is AppSelectionBehavior.MultiSelect -> {
                if (behavior.matchByPackageName) {
                    filteredByProfileAndSearch
                        .filter { !effectiveSelectedKeys.contains(it.packageName) }
                        .distinctBy { it.packageName }
                        .sortedWith(AppSelectorRepository.appComparator)
                } else {
                    filteredByProfileAndSearch
                        .filter { !effectiveSelectedKeys.contains(it.selectionKey) }
                        .sortedWith(AppSelectorRepository.appComparator)
                }
            }
        }
    }

    val resolvedTitle = config.title.ifBlank { stringResource(R.string.avium_selector_default_title) }

    when (config.style) {
        AppSelectorStyle.FULLSCREEN -> {
            FullscreenSelectorHost(
                title = resolvedTitle,
                showBackButton = config.showBackButton,
                onBack = onClose,
                modifier = modifier,
            ) { innerPadding ->
                SelectorBody(
                    config = config,
                    profiles = profiles,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    privateSpaceState = privateSpaceState,
                    privateSpaceBusy = privateSpaceBusy,
                    privateUnavailable = privateUnavailable,
                    onPrivateSpaceAction = ::handlePrivateSpaceAction,
                    isLoading = isLoading,
                    selectedKeys = effectiveSelectedKeys,
                    selectedKeysCount = effectiveSelectedKeys.size,
                    selectedInfos = selectedInfos,
                    availableApps = availableApps,
                    isFloating = false,
                    isDialog = false,
                    onPickApp = onAppPicked,
                    onToggleApp = onToggleApp,
                    onReorderKeys = onReorderKeys,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                )
            }
        }

        AppSelectorStyle.FLOATING_BLUR -> {
            FloatingSelectorHost(
                title = resolvedTitle,
                headerIconRes = config.floatingHeaderIconRes,
                blurActive = blurActive,
                onClose = onClose,
                modifier = modifier,
            ) {
                SelectorBody(
                    config = config,
                    profiles = profiles,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    privateSpaceState = privateSpaceState,
                    privateSpaceBusy = privateSpaceBusy,
                    privateUnavailable = privateUnavailable,
                    onPrivateSpaceAction = ::handlePrivateSpaceAction,
                    isLoading = isLoading,
                    selectedKeys = effectiveSelectedKeys,
                    selectedKeysCount = effectiveSelectedKeys.size,
                    selectedInfos = selectedInfos,
                    availableApps = availableApps,
                    isFloating = true,
                    isDialog = false,
                    onPickApp = onAppPicked,
                    onToggleApp = onToggleApp,
                    onReorderKeys = onReorderKeys,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }

        AppSelectorStyle.DIALOG -> {
            DialogSelectorHost(
                title = resolvedTitle,
                headerIconRes = config.floatingHeaderIconRes,
                onClose = onClose,
                modifier = modifier,
            ) {
                SelectorBody(
                    config = config,
                    profiles = profiles,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    privateSpaceState = privateSpaceState,
                    privateSpaceBusy = privateSpaceBusy,
                    privateUnavailable = privateUnavailable,
                    onPrivateSpaceAction = ::handlePrivateSpaceAction,
                    isLoading = isLoading,
                    selectedKeys = effectiveSelectedKeys,
                    selectedKeysCount = effectiveSelectedKeys.size,
                    selectedInfos = selectedInfos,
                    availableApps = availableApps,
                    isFloating = false,
                    isDialog = true,
                    onPickApp = onAppPicked,
                    onToggleApp = onToggleApp,
                    onReorderKeys = onReorderKeys,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }

        AppSelectorStyle.EMBEDDED -> {
            SelectorBody(
                config = config,
                profiles = profiles,
                activeTab = activeTab,
                onSelectTab = { activeTab = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                privateSpaceState = privateSpaceState,
                privateSpaceBusy = privateSpaceBusy,
                privateUnavailable = privateUnavailable,
                onPrivateSpaceAction = ::handlePrivateSpaceAction,
                isLoading = isLoading,
                selectedKeys = effectiveSelectedKeys,
                selectedKeysCount = effectiveSelectedKeys.size,
                selectedInfos = selectedInfos,
                availableApps = availableApps,
                isFloating = false,
                isDialog = false,
                onPickApp = onAppPicked,
                onToggleApp = onToggleApp,
                onReorderKeys = onReorderKeys,
                modifier = modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FullscreenSelectorHost(
    title: String,
    showBackButton: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (PaddingValues) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
    )
    val containerColor = MaterialTheme.colorScheme.surfaceContainer

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = containerColor,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            LargeFlexibleTopAppBar(
                title = {
                    Text(
                        text = title,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        val backDesc = stringResource(com.android.internal.R.string.action_bar_up_description)
                        FilledTonalIconButton(
                            onClick = onBack,
                            shapes = IconButtonDefaults.shapes(
                                shape = IconButtonDefaults.smallRoundShape,
                                pressedShape = IconButtonDefaults.smallPressedShape,
                            ),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier
                                .padding(start = 12.dp, end = 4.dp)
                                .size(40.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.avium_selector_ic_back),
                                contentDescription = backDesc,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = containerColor,
                    scrolledContainerColor = containerColor,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        content = content,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingSelectorHost(
    title: String,
    headerIconRes: Int?,
    blurActive: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val surfaceColor = if (blurActive) {
        Color.Transparent
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val closeDesc = stringResource(R.string.avium_selector_close)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = surfaceColor,
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(28.dp)),
    ) {
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(fastEffects),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp, top = 16.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (headerIconRes != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(headerIconRes),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FilledTonalIconButton(
                        onClick = onClose,
                        shapes = IconButtonDefaults.shapes(
                            shape = IconButtonDefaults.smallRoundShape,
                            pressedShape = IconButtonDefaults.smallPressedShape,
                        ),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.semantics { contentDescription = closeDesc },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                content()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DialogSelectorHost(
    title: String,
    headerIconRes: Int?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val defaultSpatial = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = entered,
            enter = fadeIn(fastEffects) + scaleIn(initialScale = 0.94f, animationSpec = defaultSpatial),
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp)),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (headerIconRes != null) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(headerIconRes),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    content()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(
                            onClick = onClose,
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = stringResource(android.R.string.cancel))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorBody(
    config: AppSelectorConfig,
    profiles: List<AppProfileTab>,
    activeTab: AppProfileTab,
    onSelectTab: (AppProfileTab) -> Unit,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    privateSpaceState: PrivateSpaceState,
    privateSpaceBusy: Boolean,
    privateUnavailable: Boolean,
    onPrivateSpaceAction: () -> Unit,
    isLoading: Boolean,
    selectedKeys: List<String>,
    selectedKeysCount: Int,
    selectedInfos: List<SelectableApp>,
    availableApps: List<SelectableApp>,
    isFloating: Boolean,
    isDialog: Boolean,
    onPickApp: (SelectableApp) -> Unit,
    onToggleApp: (SelectableApp, Boolean) -> Unit,
    onReorderKeys: (String, String) -> Boolean,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val isSinglePick = config.behavior is AppSelectionBehavior.SinglePick
    val singleSelectConfig = config.behavior as? AppSelectionBehavior.SingleSelect
    val isUnifiedList = isSinglePick || singleSelectConfig != null
    val multiConfig = config.behavior as? AppSelectionBehavior.MultiSelect

    var hasAutoScrolled by remember(activeTab) { mutableStateOf(false) }
    LaunchedEffect(isLoading, availableApps, singleSelectConfig, activeTab) {
        if (!hasAutoScrolled &&
            !isLoading &&
            availableApps.isNotEmpty() &&
            singleSelectConfig != null &&
            searchQuery.isBlank() &&
            selectedKeys.isNotEmpty()
        ) {
            val targetIdx = availableApps.indexOfFirst { app ->
                val matchKey = if (singleSelectConfig.matchByPackageName) app.packageName else app.selectionKey
                selectedKeys.contains(matchKey)
            }
            hasAutoScrolled = true
            if (targetIdx > 0) {
                listState.scrollToItem(targetIdx)
            }
        }
    }

    val availableStartIndex = remember(isUnifiedList, privateUnavailable, selectedInfos.size) {
        if (privateUnavailable || isUnifiedList) {
            0
        } else {
            1 + (if (selectedInfos.isEmpty()) 1 else selectedInfos.size) + 1
        }
    }

    val alphabetPositions = remember(availableApps, availableStartIndex, config.showAlphabetRail) {
        if (!config.showAlphabetRail) {
            emptyMap()
        } else {
            linkedMapOf<String, Int>().apply {
                availableApps.forEachIndexed { idx, app ->
                    putIfAbsent(app.initial, availableStartIndex + idx)
                }
            }
        }
    }

    Column(modifier = modifier) {
        if (config.showSearchBar) {
            SelectorSearchBar(
                query = searchQuery,
                onQueryChange = { next ->
                    onSearchQueryChange(next)
                    scope.launch { listState.scrollToItem(0) }
                },
                placeholder = config.searchHint ?: stringResource(R.string.avium_selector_search_hint),
                containerColor = when {
                    isFloating -> MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.85f)
                    isDialog -> MaterialTheme.colorScheme.surfaceContainerHighest
                    else -> MaterialTheme.colorScheme.surfaceBright
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        if (profiles.size > 1) {
            SelectorProfileTabs(
                profiles = profiles,
                selectedTab = activeTab,
                onSelect = { tab ->
                    if (activeTab != tab) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSelectTab(tab)
                        scope.launch { listState.scrollToItem(0) }
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        AnimatedVisibility(
            visible = activeTab == AppProfileTab.PRIVATE &&
                privateSpaceState != PrivateSpaceState.NOT_APPLICABLE,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec()),
        ) {
            SelectorPrivateSpaceCard(
                state = privateSpaceState,
                busy = privateSpaceBusy,
                onAction = onPrivateSpaceAction,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (isLoading && !privateUnavailable) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    ContainedLoadingIndicator()
                }
            } else if (!privateUnavailable) {
                val railReservedEnd = if (alphabetPositions.isNotEmpty()) 36.dp else 16.dp
                val canReorder = multiConfig?.allowReorder == true &&
                    searchQuery.isBlank() &&
                    selectedInfos.size > 1
                val latestSelectedInfos by rememberUpdatedState(selectedInfos)
                var draggingKey by remember { mutableStateOf<String?>(null) }
                var dragOffsetY by remember { mutableFloatStateOf(0f) }

                LaunchedEffect(canReorder, activeTab, searchQuery) {
                    if (!canReorder && draggingKey != null) {
                        draggingKey = null
                        dragOffsetY = 0f
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = railReservedEnd,
                        top = 4.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (isUnifiedList) {
                        if (availableApps.isEmpty()) {
                            item(key = "single_empty") {
                                SelectorEmptyCard(
                                    text = if (searchQuery.isBlank()) {
                                        config.emptyListText ?: stringResource(R.string.avium_selector_profile_no_apps)
                                    } else {
                                        stringResource(R.string.avium_selector_search_no_results)
                                    },
                                    modifier = animateSelectorItem(),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = availableApps,
                                key = { _, app -> "pick_${app.selectionKey}" },
                            ) { index, app ->
                                val isRadioSelected = singleSelectConfig != null && selectedKeys.contains(
                                    if (singleSelectConfig.matchByPackageName) app.packageName else app.selectionKey,
                                )
                                SelectorAppRow(
                                    app = app,
                                    position = selectorCardPositionFor(index, availableApps.size),
                                    isSinglePick = isSinglePick,
                                    isSingleSelect = singleSelectConfig != null,
                                    isRadioSelected = isRadioSelected,
                                    showPackageName = config.showPackageName,
                                    isSelectedSection = false,
                                    showDragHandle = false,
                                    isFloating = isFloating,
                                    isDragging = false,
                                    dragTranslationY = 0f,
                                    onClick = {
                                        view.performHapticFeedback(
                                            if (singleSelectConfig != null) {
                                                HapticFeedbackConstants.CLOCK_TICK
                                            } else {
                                                HapticFeedbackConstants.CONTEXT_CLICK
                                            },
                                        )
                                        onPickApp(app)
                                    },
                                    modifier = animateSelectorItem(),
                                )
                            }
                        }
                    } else {
                        item(key = "header_selected") {
                            val maxCount = multiConfig?.maxCount
                            val badge = config.selectedBadgeFormatter?.invoke(selectedKeysCount, maxCount)
                                ?: when {
                                    maxCount != null -> stringResource(
                                        R.string.avium_selector_count_with_max,
                                        selectedKeysCount,
                                        maxCount,
                                    )
                                    selectedKeysCount > 0 -> stringResource(
                                        R.string.avium_selector_count_only,
                                        selectedKeysCount,
                                    )
                                    else -> null
                                }
                            SelectorSectionHeader(
                                title = config.selectedSectionTitle
                                    ?: stringResource(R.string.avium_selector_selected_apps),
                                trailingText = badge,
                                isFirst = true,
                            )
                        }

                        if (selectedInfos.isEmpty()) {
                            item(key = "selected_empty") {
                                SelectorEmptyCard(
                                    text = if (searchQuery.isBlank()) {
                                        config.emptySelectedText ?: stringResource(R.string.avium_selector_no_apps_selected)
                                    } else {
                                        stringResource(R.string.avium_selector_search_no_results)
                                    },
                                    modifier = animateSelectorItem(),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = selectedInfos,
                                key = { _, app -> "selected_${app.selectionKey}" },
                            ) { index, app ->
                                val keyForReorder = if (multiConfig?.matchByPackageName == true) {
                                    app.packageName
                                } else {
                                    app.selectionKey
                                }
                                val isDragging = draggingKey == keyForReorder
                                SelectorAppRow(
                                    app = app,
                                    position = selectorCardPositionFor(index, selectedInfos.size),
                                    isSinglePick = false,
                                    showPackageName = config.showPackageName,
                                    isSelectedSection = true,
                                    showDragHandle = canReorder,
                                    isFloating = isFloating,
                                    isDragging = isDragging,
                                    dragTranslationY = if (isDragging) dragOffsetY else 0f,
                                    canMoveUp = canReorder && index > 0,
                                    canMoveDown = canReorder && index < selectedInfos.lastIndex,
                                    onMoveUp = {
                                        if (index > 0) {
                                            val prev = selectedInfos[index - 1]
                                            val prevKey = if (multiConfig?.matchByPackageName == true) prev.packageName else prev.selectionKey
                                            onReorderKeys(keyForReorder, prevKey)
                                        }
                                    },
                                    onMoveDown = {
                                        if (index < selectedInfos.lastIndex) {
                                            val next = selectedInfos[index + 1]
                                            val nextKey = if (multiConfig?.matchByPackageName == true) next.packageName else next.selectionKey
                                            onReorderKeys(keyForReorder, nextKey)
                                        }
                                    },
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onToggleApp(app, false)
                                    },
                                    onDragStart = {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        draggingKey = keyForReorder
                                        dragOffsetY = 0f
                                    },
                                    onDragDelta = { deltaY, rowHeightPx ->
                                        dragOffsetY += deltaY
                                        val threshold = (rowHeightPx * 0.65f).coerceAtLeast(48f)
                                        val currentList = latestSelectedInfos
                                        val matchPkg = multiConfig?.matchByPackageName == true
                                        val currentIdx = currentList.indexOfFirst {
                                            (if (matchPkg) it.packageName else it.selectionKey) == keyForReorder
                                        }
                                        if (currentIdx >= 0) {
                                            if (dragOffsetY > threshold && currentIdx < currentList.lastIndex) {
                                                val target = currentList[currentIdx + 1]
                                                val targetKey = if (matchPkg) target.packageName else target.selectionKey
                                                if (onReorderKeys(keyForReorder, targetKey)) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    dragOffsetY -= rowHeightPx
                                                }
                                            } else if (dragOffsetY < -threshold && currentIdx > 0) {
                                                val target = currentList[currentIdx - 1]
                                                val targetKey = if (matchPkg) target.packageName else target.selectionKey
                                                if (onReorderKeys(keyForReorder, targetKey)) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    dragOffsetY += rowHeightPx
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingKey = null
                                        dragOffsetY = 0f
                                    },
                                    modifier = animateSelectorItem()
                                        .zIndex(if (isDragging) 2f else 0f),
                                )
                            }
                        }

                        item(key = "header_all") {
                            SelectorSectionHeader(
                                title = config.allSectionTitle
                                    ?: stringResource(R.string.avium_selector_all_apps),
                            )
                        }

                        if (availableApps.isEmpty() && searchQuery.isNotBlank()) {
                            item(key = "all_empty") {
                                SelectorEmptyCard(
                                    text = stringResource(R.string.avium_selector_search_no_results),
                                    modifier = animateSelectorItem(),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = availableApps,
                                key = { _, app -> "all_${app.selectionKey}" },
                            ) { index, app ->
                                SelectorAppRow(
                                    app = app,
                                    position = selectorCardPositionFor(index, availableApps.size),
                                    isSinglePick = false,
                                    showPackageName = config.showPackageName,
                                    isSelectedSection = false,
                                    showDragHandle = false,
                                    isFloating = isFloating,
                                    isDragging = false,
                                    dragTranslationY = 0f,
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onToggleApp(app, true)
                                    },
                                    modifier = animateSelectorItem(),
                                )
                            }
                        }
                    }
                }

                if (alphabetPositions.isNotEmpty()) {
                    SelectorAlphabetRail(
                        letters = alphabetPositions.keys.toList(),
                        onSelectLetter = { letter ->
                            val pos = alphabetPositions[letter] ?: return@SelectorAlphabetRail
                            scope.launch { listState.scrollToItem(pos) }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .padding(top = 8.dp, bottom = 8.dp, start = 2.dp, end = 6.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorSectionHeader(
    title: String,
    trailingText: String? = null,
    isFirst: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 8.dp,
                end = 8.dp,
                top = if (isFirst) 12.dp else 20.dp,
                bottom = 8.dp,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLargeEmphasized,
        )
        if (!trailingText.isNullOrEmpty()) {
            Badge(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = trailingText,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    SearchBarDefaults.InputField(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = { focusManager.clearFocus() },
        expanded = false,
        onExpandedChange = {},
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn(fastEffects) + scaleIn(initialScale = 0.7f, animationSpec = fastSpatial),
                exit = fadeOut(fastEffects) + scaleOut(targetScale = 0.7f, animationSpec = fastSpatial),
            ) {
                IconButton(
                    onClick = { onQueryChange("") },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        colors = SearchBarDefaults.inputFieldColors(
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledContainerColor = containerColor,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorProfileTabs(
    profiles: List<AppProfileTab>,
    selectedTab: AppProfileTab,
    onSelect: (AppProfileTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonColors = ToggleButtonDefaults.tonalToggleButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceBright,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        profiles.forEachIndexed { index, tab ->
            val labelRes = when (tab) {
                AppProfileTab.MAIN -> R.string.avium_selector_profile_main
                AppProfileTab.CLONE -> R.string.avium_selector_profile_clone
                AppProfileTab.PRIVATE -> R.string.avium_selector_profile_private
            }
            val selected = selectedTab == tab
            val shapes = when {
                profiles.size <= 1 -> ToggleButtonDefaults.shapes()
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == profiles.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            TonalToggleButton(
                checked = selected,
                onCheckedChange = { onSelect(tab) },
                shapes = shapes,
                colors = buttonColors,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = stringResource(labelRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorPrivateSpaceCard(
    state: PrivateSpaceState,
    busy: Boolean,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unavailable = state == PrivateSpaceState.NOT_CREATED || state == PrivateSpaceState.LOCKED
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
    ) {
        if (unavailable) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.avium_selector_profile_private),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Text(
                    text = stringResource(
                        if (state == PrivateSpaceState.NOT_CREATED) {
                            R.string.avium_selector_private_space_create_description
                        } else {
                            R.string.avium_selector_private_space_locked_description
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
                Button(
                    onClick = onAction,
                    enabled = !busy,
                    shapes = ButtonDefaults.shapes(),
                ) {
                    if (busy) {
                        LoadingIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(
                            if (state == PrivateSpaceState.NOT_CREATED) {
                                R.string.avium_selector_private_space_create
                            } else {
                                R.string.avium_selector_private_space_unlock
                            },
                        ),
                    )
                }
            }
        } else {
            ListItem(
                headlineContent = {
                    Text(
                        text = stringResource(R.string.avium_selector_profile_private),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                },
                trailingContent = {
                    FilledTonalButton(
                        onClick = onAction,
                        enabled = !busy,
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        if (busy) {
                            LoadingIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(text = stringResource(R.string.avium_selector_private_space_lock))
                    }
                },
                colors = ListItemDefaults.colors(
                    containerColor = Color.Transparent,
                    headlineColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    leadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorAppRow(
    app: SelectableApp,
    position: SelectorCardPosition,
    isSinglePick: Boolean,
    showPackageName: Boolean,
    isSelectedSection: Boolean,
    showDragHandle: Boolean,
    isFloating: Boolean,
    isDragging: Boolean,
    dragTranslationY: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSingleSelect: Boolean = false,
    isRadioSelected: Boolean = false,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {},
    onDragStart: () -> Unit = {},
    onDragDelta: (Float, Float) -> Unit = { _, _ -> },
    onDragEnd: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shape = animatedSelectorCardShape(
        position = if (isDragging || (isSingleSelect && isRadioSelected)) SelectorCardPosition.Single else position,
        pressed = pressed && !isDragging,
    )
    var rowHeightPx by remember { mutableFloatStateOf(160f) }

    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "selectorRowScale",
    )
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "selectorRowElevation",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isDragging -> MaterialTheme.colorScheme.secondaryContainer
            isSingleSelect && isRadioSelected -> MaterialTheme.colorScheme.secondaryContainer
            isFloating -> MaterialTheme.colorScheme.surfaceBright.copy(alpha = 0.68f)
            isSelectedSection -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)
            else -> MaterialTheme.colorScheme.surfaceBright
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "selectorRowBg",
    )

    val stateDesc = if (isSinglePick || isSingleSelect) {
        null
    } else {
        stringResource(
            if (isSelectedSection) R.string.avium_selector_remove_item
            else R.string.avium_selector_add_item,
        )
    }
    val moveUpLabel = stringResource(R.string.avium_selector_move_up)
    val moveDownLabel = stringResource(R.string.avium_selector_move_down)

    val headlineColor = if (isSingleSelect && isRadioSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val supportingColor = if (isSingleSelect && isRadioSelected) {
        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    }

    Surface(
        shape = shape,
        color = bgColor,
        shadowElevation = elevation,
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size -> if (size.height > 0) rowHeightPx = size.height.toFloat() }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = dragTranslationY
            }
            .clip(shape),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = if (showPackageName) {
                {
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                null
            },
            leadingContent = {
                SelectorDrawableImage(
                    drawable = app.icon,
                    contentDescription = app.appName,
                    size = 42.dp,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)),
                )
            },
            trailingContent = {
                if (isSingleSelect) {
                    RadioButton(
                        selected = isRadioSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                } else if (isSinglePick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (showDragHandle) {
                            val latestOnDragStart by rememberUpdatedState(onDragStart)
                            val latestOnDragDelta by rememberUpdatedState(onDragDelta)
                            val latestOnDragEnd by rememberUpdatedState(onDragEnd)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .pointerInput(app.selectionKey) {
                                        detectDragGestures(
                                            onDragStart = { latestOnDragStart() },
                                            onDragEnd = { latestOnDragEnd() },
                                            onDragCancel = { latestOnDragEnd() },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                latestOnDragDelta(dragAmount.y, rowHeightPx)
                                            },
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.avium_selector_ic_drag_handle),
                                    contentDescription = stringResource(R.string.avium_selector_drag_handle),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        val pillBg by animateColorAsState(
                            targetValue = if (isSelectedSection) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "selectorBadgeBg",
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (isSelectedSection) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "selectorBadgeFg",
                        )
                        Surface(
                            shape = CircleShape,
                            color = pillBg,
                            modifier = Modifier.size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                AnimatedContent(
                                    targetState = isSelectedSection,
                                    transitionSpec = {
                                        (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith
                                            (fadeOut() + scaleOut(targetScale = 0.6f))
                                    },
                                    label = "selectorRowIcon",
                                ) { selected ->
                                    Icon(
                                        imageVector = if (selected) Icons.Filled.Check else Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = pillFg,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = headlineColor,
                supportingColor = supportingColor,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .semantics(mergeDescendants = true) {
                    if (isSingleSelect) selected = isRadioSelected
                    if (stateDesc != null) stateDescription = stateDesc
                    val a11yActions = buildList {
                        if (canMoveUp) {
                            add(CustomAccessibilityAction(moveUpLabel) { onMoveUp(); true })
                        }
                        if (canMoveDown) {
                            add(CustomAccessibilityAction(moveDownLabel) { onMoveDown(); true })
                        }
                    }
                    if (a11yActions.isNotEmpty()) customActions = a11yActions
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = if (isSingleSelect) Role.RadioButton else null,
                    onClick = onClick,
                ),
        )
    }
}

@Composable
private fun SelectorEmptyCard(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(SelectorOuterRadius),
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = modifier.fillMaxWidth(),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingContent = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = MaterialTheme.colorScheme.onSurfaceVariant,
                leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SelectorAlphabetRail(
    letters: List<String>,
    onSelectLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val density = LocalDensity.current
    var railHeightPx by remember { mutableIntStateOf(1) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    var touchY by remember { mutableFloatStateOf(0f) }
    val latestLetters by rememberUpdatedState(letters)
    val latestOnSelectLetter by rememberUpdatedState(onSelectLetter)

    fun indexForY(y: Float): Int {
        val currentLetters = latestLetters
        if (currentLetters.isEmpty() || railHeightPx <= 0) return -1
        return ((y / railHeightPx) * currentLetters.size).toInt().coerceIn(0, currentLetters.lastIndex)
    }

    fun selectAt(y: Float) {
        touchY = y.coerceIn(0f, railHeightPx.toFloat())
        val idx = indexForY(y)
        val currentLetters = latestLetters
        if (idx in currentLetters.indices && idx != activeIndex) {
            activeIndex = idx
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            latestOnSelectLetter(currentLetters[idx])
        }
    }

    val bubbleVisible = activeIndex in letters.indices
    val fastEffects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val fastSpatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    Box(modifier = modifier) {
        val bubbleHalfPx = with(density) { 26.dp.toPx() }
        val bubbleY = (touchY - bubbleHalfPx).coerceIn(0f, (railHeightPx - bubbleHalfPx * 2f).coerceAtLeast(0f))
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset((-42 * density.density).roundToInt(), bubbleY.roundToInt()) },
        ) {
            AnimatedVisibility(
                visible = bubbleVisible,
                enter = fadeIn(fastEffects) + scaleIn(initialScale = 0.65f, animationSpec = fastSpatial),
                exit = fadeOut(fastEffects) + scaleOut(targetScale = 0.65f, animationSpec = fastSpatial),
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 26.dp,
                        topEnd = 26.dp,
                        bottomStart = 26.dp,
                        bottomEnd = 6.dp,
                    ),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(52.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = letters.getOrNull(activeIndex).orEmpty(),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .fillMaxHeight(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { if (it.height > 0) railHeightPx = it.height }
                    .pointerInput(letters) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            selectAt(down.position.y)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break
                                if (!change.pressed) break
                                change.consume()
                                selectAt(change.position.y)
                            }
                            activeIndex = -1
                        }
                    }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                letters.forEachIndexed { idx, letter ->
                    val active = idx == activeIndex
                    val letterScale by animateFloatAsState(
                        targetValue = if (active) 1.35f else 1f,
                        animationSpec = fastSpatial,
                        label = "selectorLetterScale",
                    )
                    val letterColor by animateColorAsState(
                        targetValue = if (active) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "selectorLetterColor",
                    )
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = letterColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.graphicsLayer {
                            scaleX = letterScale
                            scaleY = letterScale
                        },
                    )
                }
            }
        }
    }
}

private class SelectorDrawableKey(val drawable: Drawable, val sizePx: Int) {
    override fun equals(other: Any?): Boolean =
        other is SelectorDrawableKey && other.drawable === drawable && other.sizePx == sizePx

    override fun hashCode(): Int =
        31 * System.identityHashCode(drawable) + sizePx
}

private val selectorDrawableCache = object : LruCache<SelectorDrawableKey, ImageBitmap>(4 * 1024) {
    override fun sizeOf(key: SelectorDrawableKey, value: ImageBitmap): Int =
        ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).toInt().coerceAtLeast(1)
}

@Composable
private fun SelectorDrawableImage(
    drawable: Drawable,
    contentDescription: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val sizePx = with(LocalDensity.current) { size.roundToPx().coerceAtLeast(1) }
    val cacheKey = remember(drawable, sizePx) { SelectorDrawableKey(drawable, sizePx) }
    val immediate = remember(cacheKey) {
        selectorDrawableCache.get(cacheKey) ?: drawable.asDirectSelectorImageBitmapOrNull(sizePx)
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = immediate, key1 = cacheKey) {
        if (value == null) {
            value = withContext(Dispatchers.Default) {
                selectorDrawableCache.get(cacheKey) ?: drawable.toSelectorImageBitmap(sizePx).also {
                    selectorDrawableCache.put(cacheKey, it)
                }
            }
        }
    }
    val img = bitmap
    if (img != null) {
        Image(
            bitmap = img,
            contentDescription = contentDescription,
            modifier = modifier.size(size),
        )
    } else {
        Spacer(modifier = modifier.size(size))
    }
}

private fun Drawable.asDirectSelectorImageBitmapOrNull(sizePx: Int): ImageBitmap? {
    if (this is BitmapDrawable) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled && bmp.width == sizePx && bmp.height == sizePx) {
            return bmp.asImageBitmap()
        }
    }
    return null
}

private fun Drawable.toSelectorImageBitmap(sizePx: Int): ImageBitmap {
    asDirectSelectorImageBitmapOrNull(sizePx)?.let { return it }
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val copy = constantState?.newDrawable()?.mutate() ?: this
    copy.setBounds(0, 0, sizePx, sizePx)
    copy.draw(canvas)
    return bmp.asImageBitmap()
}
