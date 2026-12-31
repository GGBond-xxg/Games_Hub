package com.bond.md3elauncher.ui

import android.view.KeyEvent as AndroidKeyEvent
import android.view.ViewConfiguration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.bond.md3elauncher.data.GameItem
import com.bond.md3elauncher.data.InstalledApp
import com.bond.md3elauncher.data.ItemOverride
import com.bond.md3elauncher.data.LandscapeMode
import com.bond.md3elauncher.data.LauncherLayoutMode
import com.bond.md3elauncher.data.PlatformConfig
import com.bond.md3elauncher.data.PlatformKind
import com.bond.md3elauncher.data.ScraperSettings
import com.bond.md3elauncher.data.SafeMarginSettings
import com.bond.md3elauncher.data.ThemeColor
import com.bond.md3elauncher.data.ThemeMode
import com.bond.md3elauncher.i18n.I18n

@Composable
fun LauncherApp(
    platforms: List<PlatformConfig>,
    games: List<GameItem>,
    favorites: Set<String>,
    recentIds: List<String>,
    installedApps: List<InstalledApp>,
    itemOverrides: Map<String, ItemOverride>,
    androidGames: Set<String>,
    landscapeMode: LandscapeMode,
    launcherLayoutMode: LauncherLayoutMode,
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    themeColor: ThemeColor,
    safeMargins: SafeMarginSettings,
    scraperSettings: ScraperSettings,
    tabOrder: List<String>,
    itemOrders: Map<String, List<String>>,
    languageMode: String,
    isScanning: Boolean,
    showHomePrompt: Boolean,
    onPickFolder: (PlatformConfig) -> Unit,
    onSelectEmulator: (PlatformConfig, InstalledApp) -> Unit,
    onSaveLaunchConfig: (PlatformConfig, com.bond.md3elauncher.data.EmulatorLaunchConfig) -> Unit,
    onClearEmulator: (PlatformConfig) -> Unit,
    onUseInternalEmulator: (PlatformConfig) -> Unit,
    onScanPlatform: (PlatformConfig) -> Unit,
    onRescanAll: () -> Unit,
    onLaunchGame: (GameItem) -> Unit,
    onToggleFavorite: (GameItem) -> Unit,
    onToggleAndroidFavorite: (InstalledApp) -> Unit,
    onToggleAndroidGame: (InstalledApp) -> Unit,
    onAddAndroidGames: (List<InstalledApp>) -> Unit,
    onDetectAndroidGames: suspend () -> List<InstalledApp>,
    onSaveMetadata: (String, com.bond.md3elauncher.data.GameMetadata) -> Unit,
    batchState: com.bond.md3elauncher.system.BatchScrapeState,
    onStartBatch: (PlatformConfig) -> Unit,
    onCancelBatch: () -> Unit,
    onSaveItemOverride: (
        key: String,
        title: String,
        previewImageUriString: String?,
        gridImageUriString: String?
    ) -> Unit,
    onLaunchAndroidApp: (InstalledApp) -> Unit,
    onRefreshInstalledApps: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onSetLandscapeMode: (LandscapeMode) -> Unit,
    onSetLauncherLayoutMode: (LauncherLayoutMode) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetThemeColor: (ThemeColor) -> Unit,
    onSetSafeMargins: (SafeMarginSettings) -> Unit,
    onSaveScraperSettings: (ScraperSettings) -> Unit,
    onSaveTabOrder: (List<String>) -> Unit,
    onSaveItemOrder: (scope: String, order: List<String>) -> Unit,
    onSetLanguageMode: (String) -> Unit,
    isDefaultHome: Boolean,
    onExitApp: () -> Unit,
    onDismissHomePrompt: () -> Unit,
    requestedPlatformId: String? = null,
    onPlatformRequestHandled: () -> Unit = {},
    hiddenSpace: Boolean = false,
    availableApps: List<InstalledApp> = installedApps,
    onPreviousActivation: () -> Boolean = { false },
    onRegisterPreviousAction: ((() -> Unit)?) -> Unit = {},
    onReturnToMain: () -> Unit = {}
) {
    val context = LocalContext.current
    val lang = I18n.languageFor(context)
    val favoriteText = I18n.t(context, "launcher.bottom.favorite", "收藏")
    val unfavoriteText = I18n.t(context, "launcher.bottom.unfavorite", "取消收藏")
    val addText = I18n.t(context, "launcher.bottom.add", "添加")
    val removeAddText = I18n.t(context, "launcher.bottom.remove_add", "取消添加")
    val backText = I18n.t(context, "common.back", "返回")

    var tabName by rememberSaveable { mutableStateOf(if (hiddenSpace) BeaconTab.ANDROID.name else BeaconTab.NOW.name) }
    val tab = BeaconTab.valueOf(tabName)
    var setupPlatformId by rememberSaveable { mutableStateOf<String?>(null) }
    val setupPlatform = platforms.firstOrNull { it.id == setupPlatformId }
    LaunchedEffect(requestedPlatformId) {
        requestedPlatformId?.let {
            tabName = BeaconTab.SETTINGS.name
            setupPlatformId = it
            onPlatformRequestHandled()
        }
    }

    var appPickerPlatform by remember { mutableStateOf<PlatformConfig?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchDialog by rememberSaveable { mutableStateOf(false) }
    var showAllApps by rememberSaveable { mutableStateOf(false) }
    var launchSelected by remember { mutableStateOf<(() -> Unit)?>(null) }
    var launchSelectedTabName by remember { mutableStateOf<String?>(null) }
    var bottomBSelected by remember { mutableStateOf<(() -> Unit)?>(null) }
    var editSelected by remember { mutableStateOf<(() -> Unit)?>(null) }
    var bottomBLabel by rememberSaveable { mutableStateOf(favoriteText) }
    var moveSelectionUp by remember { mutableStateOf<(() -> Unit)?>(null) }
    var moveSelectionDown by remember { mutableStateOf<(() -> Unit)?>(null) }
    var editTarget by remember { mutableStateOf<EditTarget?>(null) }
    var editCenterText by remember { mutableStateOf("") }
    var controllerShortcutCaptureHandler by remember { mutableStateOf<((AndroidKeyEvent) -> Boolean)?>(null) }
    val visibleTabs = remember(games, tabOrder, tab, hiddenSpace) {
        val orderedMiddle = normalizedTabOrder(tabOrder).filter { candidate ->
            when (candidate) {
                BeaconTab.NS -> games.any { it.platformId == PlatformKind.SWITCH.name } || tab == BeaconTab.NS
                BeaconTab.PSP -> games.any { it.platformId == PlatformKind.PSP.name } || tab == BeaconTab.PSP
                BeaconTab.GBA -> games.any { it.platformId == PlatformKind.GBA.name } || tab == BeaconTab.GBA
                BeaconTab.GB -> games.any { it.platformId == PlatformKind.GB.name } || tab == BeaconTab.GB
                BeaconTab.SFC -> games.any { it.platformId == PlatformKind.SFC.name } || tab == BeaconTab.SFC
                BeaconTab.NES -> games.any { it.platformId == PlatformKind.NES.name } || tab == BeaconTab.NES
                BeaconTab.MD -> games.any { it.platformId == PlatformKind.MD.name } || tab == BeaconTab.MD
                BeaconTab.PS1 -> games.any { it.platformId == PlatformKind.PS1.name } || tab == BeaconTab.PS1
                BeaconTab.N64 -> games.any { it.platformId == PlatformKind.N64.name } || tab == BeaconTab.N64
                BeaconTab.ARCADE -> games.any { it.platformId == PlatformKind.ARCADE.name } || tab == BeaconTab.ARCADE
                BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
                BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST,
                BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> games.any { it.platformId == candidate.name } || tab == candidate
                BeaconTab.ANDROID -> true
                else -> false
            }
        }
        if (hiddenSpace) listOf(BeaconTab.RECENT, BeaconTab.ANDROID)
        else (listOf(BeaconTab.NOW, BeaconTab.RECENT) + orderedMiddle).distinct()
    }

    val gamepadScope = rememberCoroutineScope()
    val activeLaunchSelected = launchSelected.takeIf { launchSelectedTabName == tabName }
    val currentLaunchSelected by rememberUpdatedState(activeLaunchSelected)
    val currentEditSelected by rememberUpdatedState(editSelected)
    var aLongPressJob by remember { mutableStateOf<Job?>(null) }
    var aLongPressFired by remember { mutableStateOf(false) }

    fun cancelPrimaryPress() {
        aLongPressJob?.cancel()
        aLongPressJob = null
        aLongPressFired = false
    }

    fun isPrimaryKey(key: Key): Boolean = key == Key.ButtonA ||
        key == Key.A ||
        key == Key.DirectionCenter ||
        key == Key.Enter ||
        key == Key.NumPadEnter

    fun isShortcutKey(key: Key): Boolean = key == Key.ButtonL1 ||
        key == Key.ButtonR1 ||
        key == Key.ButtonY ||
        key == Key.Y ||
        key == Key.ButtonX ||
        key == Key.X ||
        key == Key.ButtonB ||
        key == Key.B

    fun isMoveOrderKey(nativeEvent: AndroidKeyEvent): Boolean =
        nativeEvent.keyCode == AndroidKeyEvent.KEYCODE_BUTTON_THUMBL ||
            nativeEvent.keyCode == AndroidKeyEvent.KEYCODE_BUTTON_THUMBR

    fun startPrimaryPress(): Boolean {
        if (aLongPressJob == null && !aLongPressFired) {
            aLongPressJob = gamepadScope.launch {
                delay(ViewConfiguration.getLongPressTimeout().toLong())
                val edit = currentEditSelected
                if (edit != null) {
                    aLongPressFired = true
                    aLongPressJob = null
                    edit()
                }
            }
        }
        return currentLaunchSelected != null || currentEditSelected != null
    }

    fun finishPrimaryPress(): Boolean {
        val fired = aLongPressFired
        val hadAction = currentLaunchSelected != null || currentEditSelected != null
        aLongPressJob?.cancel()
        aLongPressJob = null
        aLongPressFired = false
        if (!fired) {
            currentLaunchSelected?.invoke()
        }
        return hadAction
    }

    fun estimatedBottomBLabel(next: BeaconTab): String {
        return when (next) {
            BeaconTab.NOW -> {
                val hasFavoriteGame = games.any { it.id in favorites }
                val hasFavoriteApp = installedApps.any { "app:${it.packageName}" in favorites }
                if (hasFavoriteGame || hasFavoriteApp) unfavoriteText else favoriteText
            }
            BeaconTab.PSP -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.PSP.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.NS -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.SWITCH.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.GBA -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.GBA.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.GB -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.GB.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.SFC -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.SFC.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.NES -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.NES.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.MD -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.MD.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.PS1 -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.PS1.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.N64 -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.N64.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.ARCADE -> {
                val first = games.firstOrNull { it.platformId == PlatformKind.ARCADE.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
            BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST,
            BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> {
                val first = games.firstOrNull { it.platformId == next.name }
                if (first != null && first.id in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.ANDROID -> {
                val first = installedApps.firstOrNull { "app:${it.packageName}" in androidGames }
                val key = first?.let { "app:${it.packageName}" }
                if (key != null && key in favorites) unfavoriteText else favoriteText
            }
            BeaconTab.RECENT -> if (recentIds.firstOrNull() in favorites) unfavoriteText else favoriteText
            BeaconTab.SETTINGS -> favoriteText
        }
    }

    fun estimatedAndroidAddLabel(): String {
        val first = availableApps.firstOrNull()
        val key = first?.let { "app:${it.packageName}" }
        return if (hiddenSpace) {
            I18n.t(context, if (key != null && key in androidGames) "space.hidden.remove" else "space.hidden.add", "")
        } else if (key != null && key in androidGames) removeAddText else addText
    }

    fun selectTab(next: BeaconTab) {
        appPickerPlatform = null
        showAllApps = false
        setupPlatformId = null
        searchQuery = ""
        showSearchDialog = false
        bottomBSelected = null
        editSelected = null
        cancelPrimaryPress()
        moveSelectionUp = null
        moveSelectionDown = null
        bottomBLabel = estimatedBottomBLabel(next)
        editTarget = null
        tabName = next.name
    }

    fun publishLaunchSelected(action: (() -> Unit)?) {
        launchSelected = action
        launchSelectedTabName = tabName
    }

    fun openAndroidApps() {
        appPickerPlatform = null
        showAllApps = true
        searchQuery = ""
        showSearchDialog = false
        launchSelected = null
        bottomBSelected = null
        editSelected = null
        cancelPrimaryPress()
        moveSelectionUp = null
        moveSelectionDown = null
        bottomBLabel = estimatedAndroidAddLabel()
        editTarget = null
        onRefreshInstalledApps()
    }

    fun goBackOneStep() {
        when {
            editTarget != null -> editTarget = null
            showSearchDialog -> showSearchDialog = false
            appPickerPlatform != null -> appPickerPlatform = null
            setupPlatformId != null -> setupPlatformId = null
            showAllApps -> {
                showAllApps = false
                bottomBSelected = null
                moveSelectionUp = null
                moveSelectionDown = null
                bottomBLabel = estimatedBottomBLabel(tab)
            }
            tab != (if (hiddenSpace) BeaconTab.ANDROID else BeaconTab.NOW) ->
                selectTab(if (hiddenSpace) BeaconTab.ANDROID else BeaconTab.NOW)
            !isDefaultHome -> onExitApp()
            else -> Unit
        }
    }

    BackHandler(enabled = true) { goBackOneStep() }

    val colors = MaterialTheme.colorScheme

    LaunchedEffect(setupPlatformId) {
        if (setupPlatformId != null) {
            launchSelected = null
            bottomBSelected = null
            editSelected = null
            cancelPrimaryPress()
            moveSelectionUp = null
            moveSelectionDown = null
        }
    }

    val isBackPage = appPickerPlatform != null || editTarget != null || setupPlatform != null || (tab == BeaconTab.SETTINGS && !showAllApps)
    val hiddenEmpty = hiddenSpace && tab == BeaconTab.ANDROID && !showAllApps && installedApps.isEmpty()
    val hiddenLibrary = hiddenSpace && !isBackPage && !showAllApps
    val bottomBAction: (() -> Unit)? = if (hiddenEmpty && !isBackPage) {
        { openAndroidApps() }
    } else if (isBackPage) {
        { goBackOneStep() }
    } else if (hiddenLibrary) {
        null
    } else {
        { bottomBSelected?.invoke() }
    }
    val bottomBDisplayLabel = if (isBackPage) backText
        else if (hiddenEmpty) I18n.t(context, "space.hidden.add_apps", "Add apps") else bottomBLabel
    val bottomSearchAction: (() -> Unit)? = if (isBackPage) null else ({ showSearchDialog = true })

    fun setMoveSelectionActions(up: (() -> Unit)?, down: (() -> Unit)?) {
        moveSelectionUp = up
        moveSelectionDown = down
    }



    LaunchedEffect(lang, tab, favorites, androidGames, games, installedApps, showAllApps, isBackPage) {
        if (!isBackPage && bottomBSelected == null) {
            bottomBLabel = if (showAllApps) {
                estimatedAndroidAddLabel()
            } else {
                estimatedBottomBLabel(tab)
            }
        }
    }

    LaunchedEffect(isBackPage, showAllApps, tab) {
        if (isBackPage || (tab == BeaconTab.SETTINGS && !showAllApps)) {
            moveSelectionUp = null
            moveSelectionDown = null
            if (isBackPage) {
                editSelected = null
                cancelPrimaryPress()
            }
        }
    }

    fun activatePrevious() {
        if (hiddenSpace) return
        cancelPrimaryPress()
        if (!onPreviousActivation()) {
            selectTab(previousTab(if (tab in visibleTabs) tab else BeaconTab.NOW, visibleTabs))
        }
    }

    val currentPreviousAction by rememberUpdatedState<() -> Unit> { activatePrevious() }
    DisposableEffect(controllerShortcutCaptureHandler, showSearchDialog) {
        // Activity-level routing also works when a settings page has no focused Compose child.
        // Hand binding dialogs and text entry back to their existing key handlers.
        onRegisterPreviousAction(if (controllerShortcutCaptureHandler != null || showSearchDialog) null else ({ currentPreviousAction() }))
        onDispose { onRegisterPreviousAction(null) }
    }

    fun handleGamepadShortcut(key: Key): Boolean {
        return when (key) {
            Key.ButtonL1 -> {
                activatePrevious()
                true
            }
            Key.ButtonR1 -> {
                selectTab(nextTab(if (tab in visibleTabs) tab else BeaconTab.NOW, visibleTabs))
                true
            }
            Key.ButtonY, Key.Y -> {
                selectTab(BeaconTab.SETTINGS)
                true
            }
            Key.ButtonX, Key.X -> {
                bottomSearchAction?.invoke()
                bottomSearchAction != null
            }
            Key.ButtonB, Key.B -> {
                bottomBAction?.invoke()
                bottomBAction != null
            }
            else -> false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (LocalThemePreferences.current.style != com.bond.md3elauncher.data.ThemeStyle.M3) androidx.compose.ui.graphics.Color.Transparent else colors.surface)
            .onPreviewKeyEvent { event ->
                controllerShortcutCaptureHandler?.let { handler ->
                    return@onPreviewKeyEvent handler(event.nativeKeyEvent)
                }
                if (showSearchDialog) return@onPreviewKeyEvent false
                val selectionPage = !isBackPage
                when (event.type) {
                    KeyEventType.KeyDown -> when {
                        selectionPage && isMoveOrderKey(event.nativeKeyEvent) -> true
                        selectionPage && isPrimaryKey(event.key) -> startPrimaryPress()
                        isShortcutKey(event.key) -> true
                        else -> false
                    }
                    KeyEventType.KeyUp -> when {
                        selectionPage && event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BUTTON_THUMBL -> {
                            cancelPrimaryPress()
                            moveSelectionUp?.invoke()
                            moveSelectionUp != null
                        }
                        selectionPage && event.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_BUTTON_THUMBR -> {
                            cancelPrimaryPress()
                            moveSelectionDown?.invoke()
                            moveSelectionDown != null
                        }
                        selectionPage && isPrimaryKey(event.key) -> finishPrimaryPress()
                        event.key == Key.ButtonB || event.key == Key.B -> {
                            cancelPrimaryPress()
                            bottomBAction?.invoke()
                            bottomBAction != null
                        }
                        event.key == Key.ButtonL1 -> {
                            activatePrevious()
                            true
                        }
                        selectionPage -> handleGamepadShortcut(event.key)
                        else -> false
                    }
                    else -> false
                }
            }
    ) {
        androidx.compose.material3.Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = safeMargins.leftDp.dp, end = safeMargins.rightDp.dp),
            color = if (LocalThemePreferences.current.style != com.bond.md3elauncher.data.ThemeStyle.M3) androidx.compose.ui.graphics.Color.Transparent else colors.surface,
            shape = RoundedCornerShape(0.dp),
            tonalElevation = 0.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                BeaconTopBar(
                    tabs = visibleTabs,
                    selected = tab,
                    onSelect = { selectTab(it) },
                    onPrevious = ::activatePrevious,
                    onNext = { selectTab(nextTab(if (tab in visibleTabs) tab else BeaconTab.NOW, visibleTabs)) },
                    onReturnToMain = if (hiddenSpace) onReturnToMain else null,
                    onOpenHiddenGames = if (hiddenSpace && (isBackPage || showAllApps))
                        ({ selectTab(BeaconTab.ANDROID) }) else null,
                    beforeStatus = if (hiddenSpace) ({
                        HiddenSpaceAddAction(onManage = ::openAndroidApps)
                    }) else if (showAllApps && appPickerPlatform == null && editTarget == null && setupPlatform == null) ({
                        AndroidGameDetectionAction(
                            taggedApps = androidGames,
                            onScan = onDetectAndroidGames,
                            onAdd = onAddAndroidGames
                        )
                    }) else null
                )

                Box(Modifier.weight(1f)) {
                    val pickerPlatform = appPickerPlatform
                    if (pickerPlatform != null) {
                        AppPickerPage(
                            platform = pickerPlatform,
                            apps = availableApps,
                            onBack = { appPickerPlatform = null },
                            onRefresh = onRefreshInstalledApps,
                            onSelect = { app ->
                                onSelectEmulator(pickerPlatform, app)
                                appPickerPlatform = null
                            }
                        )
                    } else if (editTarget != null) {
                        EditItemPage(
                            target = editTarget!!,
                            onSaveMetadata = { onSaveMetadata(editTarget!!.key, it) },
                            scraperSettings = scraperSettings,
                            onBack = {
                                editCenterText = ""
                                editTarget = null
                            },
                            onFooterTextChange = { editCenterText = it },
                            onSave = { title, previewImageUriString, gridImageUriString ->
                                onSaveItemOverride(
                                    editTarget!!.key,
                                    title,
                                    previewImageUriString,
                                    gridImageUriString
                                )
                                editCenterText = ""
                                editTarget = null
                            }
                        )
                    } else if (setupPlatform != null) {
                        PlatformSetupScreen(
                            platform = setupPlatform,
                            emulatorApp = installedApps.firstOrNull { it.packageName == setupPlatform.emulatorPackage },
                            isScanning = isScanning,
                            onBack = { setupPlatformId = null },
                            onPickFolder = { onPickFolder(setupPlatform) },
                            onPickEmulator = { appPickerPlatform = setupPlatform },
                            onClearEmulator = { onClearEmulator(setupPlatform) },
                            onUseInternalEmulator = { onUseInternalEmulator(setupPlatform) },
                            onScan = { onScanPlatform(setupPlatform) },
                            onSaveLaunchConfig = { onSaveLaunchConfig(setupPlatform, it) },
                            batchState = batchState,
                            onStartBatch = { onStartBatch(setupPlatform) },
                            onCancelBatch = onCancelBatch
                        )
                    } else if (showAllApps) {
                        Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                                AndroidBeaconScreen(
                                    apps = availableApps,
                                    favorites = favorites,
                                    taggedApps = androidGames,
                                    itemOverrides = itemOverrides,
                                    query = searchQuery,
                                    layoutMode = launcherLayoutMode,
                                    itemOrder = itemOrders["android_all"].orEmpty(),
                                    onSaveItemOrder = { order -> onSaveItemOrder("android_all", order) },
                                    onLaunchSelectedChange = { publishLaunchSelected(it) },
                                    onToggleSelectedChange = { bottomBSelected = it },
                                    onEditSelectedChange = { editSelected = it },
                                    onBottomBLabelChange = { bottomBLabel = it },
                                    onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                    onEdit = { editTarget = it },
                                    onLaunchAndroidApp = onLaunchAndroidApp,
                                    onToggleAndroidFavorite = onToggleAndroidFavorite,
                                    onToggleAndroidTag = onToggleAndroidGame,
                                    hiddenSpace = hiddenSpace,
                                    onlyTagged = false
                                )
                            }
                        }
                    } else {
                        when (tab) {
                            BeaconTab.NOW -> FavoritesBeaconScreen(
                                games = games,
                                favorites = favorites,
                                installedApps = installedApps,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["favorites"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("favorites", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite,
                                onLaunchAndroidApp = onLaunchAndroidApp,
                                onToggleAndroidFavorite = onToggleAndroidFavorite
                            )

                            BeaconTab.RECENT -> FavoritesBeaconScreen(
                                games = games,
                                favorites = favorites,
                                recentIds = recentIds,
                                installedApps = installedApps,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["recent"].orEmpty() + recentIds,
                                onSaveItemOrder = { order -> onSaveItemOrder("recent", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite,
                                onLaunchAndroidApp = onLaunchAndroidApp,
                                onToggleAndroidFavorite = onToggleAndroidFavorite,
                                showFavoriteActions = !hiddenSpace
                            )

                            BeaconTab.NS -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.SWITCH },
                                games = games.filter { it.platformId == PlatformKind.SWITCH.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.SWITCH.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.SWITCH.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.PSP -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.PSP },
                                games = games.filter { it.platformId == PlatformKind.PSP.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.PSP.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.PSP.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.GBA -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.GBA },
                                games = games.filter { it.platformId == PlatformKind.GBA.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.GBA.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.GBA.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.GB -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.GB },
                                games = games.filter { it.platformId == PlatformKind.GB.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.GB.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.GB.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )



                            BeaconTab.SFC -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.SFC },
                                games = games.filter { it.platformId == PlatformKind.SFC.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.SFC.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.SFC.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.NES -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.NES },
                                games = games.filter { it.platformId == PlatformKind.NES.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.NES.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.NES.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.MD -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.MD },
                                games = games.filter { it.platformId == PlatformKind.MD.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.MD.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.MD.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.PS1 -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.PS1 },
                                games = games.filter { it.platformId == PlatformKind.PS1.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.PS1.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.PS1.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.N64 -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.N64 },
                                games = games.filter { it.platformId == PlatformKind.N64.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.N64.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.N64.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.ARCADE -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.kind == PlatformKind.ARCADE },
                                games = games.filter { it.platformId == PlatformKind.ARCADE.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${PlatformKind.ARCADE.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${PlatformKind.ARCADE.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
                            BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST,
                            BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> PlatformBeaconScreen(
                                platform = platforms.firstOrNull { it.id == tab.name },
                                games = games.filter { it.platformId == tab.name },
                                favorites = favorites,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["platform:${tab.name}"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("platform:${tab.name}", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onOpenPlatform = { setupPlatformId = it.id },
                                onLaunchGame = onLaunchGame,
                                onToggleFavorite = onToggleFavorite
                            )

                            BeaconTab.ANDROID -> AndroidBeaconScreen(
                                apps = installedApps.filter { "app:${it.packageName}" in androidGames },
                                favorites = favorites,
                                taggedApps = androidGames,
                                itemOverrides = itemOverrides,
                                query = searchQuery,
                                layoutMode = launcherLayoutMode,
                                itemOrder = itemOrders["android_games"].orEmpty(),
                                onSaveItemOrder = { order -> onSaveItemOrder("android_games", order) },
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onToggleSelectedChange = { bottomBSelected = it },
                                onEditSelectedChange = { editSelected = it },
                                onBottomBLabelChange = { bottomBLabel = it },
                                onMoveSelectionActionsChange = { up, down -> setMoveSelectionActions(up, down) },
                                onEdit = { editTarget = it },
                                onLaunchAndroidApp = onLaunchAndroidApp,
                                onToggleAndroidFavorite = onToggleAndroidFavorite,
                                onToggleAndroidTag = onToggleAndroidGame,
                                hiddenSpace = hiddenSpace,
                                onManageApps = ::openAndroidApps,
                                onlyTagged = true
                            )

                            BeaconTab.SETTINGS -> SettingsBeaconScreen(
                                platforms = platforms,
                                installedApps = availableApps,
                                favorites = favorites,
                                androidGames = androidGames,
                                landscapeMode = landscapeMode,
                                themeMode = themeMode,
                                useDynamicColor = useDynamicColor,
                                themeColor = themeColor,
                                safeMargins = safeMargins,
                                scraperSettings = scraperSettings,
                                tabOrder = tabOrder,
                                languageMode = languageMode,
                                isScanning = isScanning,
                                onOpenPlatform = { setupPlatformId = it.id },
                                onOpenAndroid = ::openAndroidApps,
                                onOpenHomeSettings = onOpenHomeSettings,
                                onRescanAll = onRescanAll,
                                onSetLandscapeMode = onSetLandscapeMode,
                                onSetThemeMode = onSetThemeMode,
                                onSetDynamicColor = onSetDynamicColor,
                                onSetThemeColor = onSetThemeColor,
                                onSetSafeMargins = onSetSafeMargins,
                                onSaveScraperSettings = onSaveScraperSettings,
                                onSaveTabOrder = onSaveTabOrder,
                                onSetLanguageMode = onSetLanguageMode,
                                onLaunchSelectedChange = { publishLaunchSelected(it) },
                                onControllerShortcutCaptureHandlerChange = { controllerShortcutCaptureHandler = it }
                            )
                        }
                    }

                    if (isScanning) {
                        HubLinearProgressIndicator(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                        )
                    }
                }

                BeaconBottomBar(
                    onBAction = bottomBAction,
                    bLabel = bottomBDisplayLabel,
                    onSettings = if (!isBackPage) {
                        {
                            if (tab != BeaconTab.SETTINGS || showAllApps || setupPlatformId != null || appPickerPlatform != null || editTarget != null) {
                                selectTab(BeaconTab.SETTINGS)
                            }
                        }
                    } else {
                        null
                    },
                    onSearch = bottomSearchAction,
                    onMoveUp = if (!isBackPage) moveSelectionUp else null,
                    onMoveDown = if (!isBackPage) moveSelectionDown else null,
                    layoutMode = launcherLayoutMode,
                    onLayoutModeChange = if (!isBackPage) onSetLauncherLayoutMode else null,
                    onLaunchSelected = if (
                        editTarget == null &&
                        appPickerPlatform == null &&
                        launchSelected != null
                    ) {
                        { activeLaunchSelected?.invoke() }
                    } else {
                        null
                    },
                    centerText = if (editTarget != null) {
                        editCenterText
                    } else if (showAllApps) {
                        I18n.t(context, "launcher.center.all_apps", "全部应用")
                    } else {
                        when (tab) {
                            BeaconTab.NOW -> I18n.t(context, "launcher.center.favorites", "收藏")
                            BeaconTab.RECENT -> I18n.t(context, "launcher.recent", "Recent")
                            BeaconTab.NS -> I18n.t(context, "launcher.center.ns", "NS 游戏")
                            BeaconTab.ANDROID -> I18n.t(context, "launcher.center.android", "安卓游戏")
                            BeaconTab.PSP -> I18n.t(context, "launcher.center.psp", "PSP 游戏")
                            BeaconTab.GBA -> I18n.t(context, "launcher.center.gba", "GBA 游戏")
                            BeaconTab.GB -> I18n.t(context, "launcher.center.gb", "GB/GBC 游戏")
                            BeaconTab.SFC -> I18n.t(context, "launcher.center.sfc", "SFC/SNES 游戏")
                            BeaconTab.NES -> I18n.t(context, "launcher.center.nes", "FC 游戏")
                            BeaconTab.MD -> I18n.t(context, "launcher.center.md", "MD/Genesis 游戏")
                            BeaconTab.PS1 -> I18n.t(context, "launcher.center.ps1", "PS1 游戏")
                            BeaconTab.N64 -> I18n.t(context, "launcher.center.n64", "N64 游戏")
                            BeaconTab.ARCADE -> I18n.t(context, "launcher.center.arcade", "街机游戏")
                            BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
                            BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST,
                            BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> I18n.t(context, "launcher.center.platform", "{platform} games", "platform" to tab.localizedLabel(context))
                            BeaconTab.SETTINGS -> I18n.t(context, "launcher.center.settings", "设置")
                        }
                    }
                )
            }
        }
    }

    if (showSearchDialog) {
        SearchDialog(
            title = when {
                setupPlatform != null -> I18n.t(context, "launcher.search.current_page", "搜索当前页面")
                showAllApps -> I18n.t(context, "launcher.search.all_apps", "搜索全部应用")
                tab == BeaconTab.NOW -> I18n.t(context, "launcher.search.favorites", "搜索收藏")
                tab == BeaconTab.RECENT -> I18n.t(context, "launcher.recent", "Recent")
                tab == BeaconTab.NS -> I18n.t(context, "launcher.search.ns", "搜索 NS 游戏")
                tab == BeaconTab.ANDROID -> I18n.t(context, "launcher.search.android", "搜索安卓游戏")
                tab == BeaconTab.PSP -> I18n.t(context, "launcher.search.psp", "搜索 PSP 游戏")
                tab == BeaconTab.GBA -> I18n.t(context, "launcher.search.gba", "搜索 GBA 游戏")
                tab == BeaconTab.GB -> I18n.t(context, "launcher.search.gb", "搜索 GB/GBC 游戏")
                tab == BeaconTab.SFC -> I18n.t(context, "launcher.search.sfc", "搜索 SFC/SNES 游戏")
                tab == BeaconTab.NES -> I18n.t(context, "launcher.search.nes", "搜索 FC/NES 游戏")
                tab == BeaconTab.MD -> I18n.t(context, "launcher.search.md", "搜索 MD/Genesis 游戏")
                tab == BeaconTab.PS1 -> I18n.t(context, "launcher.search.ps1", "搜索 PS1 游戏")
                tab == BeaconTab.N64 -> I18n.t(context, "launcher.search.n64", "搜索 N64 游戏")
                tab == BeaconTab.ARCADE -> I18n.t(context, "launcher.search.arcade", "搜索街机游戏")
                tab == BeaconTab.SETTINGS -> I18n.t(context, "launcher.search.settings", "搜索设置")
                else -> I18n.t(context, "common.search", "搜索")
            },
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onClear = { searchQuery = "" },
            onDismiss = { showSearchDialog = false }
        )
    }

    if (showHomePrompt) {
        HubAlertDialog(
            onDismissRequest = onDismissHomePrompt,
            title = { Text(I18n.t(context, "launcher.home.title", "设为默认桌面？"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
            text = { Text(I18n.t(context, "launcher.home.text", "如果这台设备主要用来玩游戏，可以把这个 App 设为默认桌面。以后按 Home 键会回到这里。"), maxLines = 4, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
            confirmButton = {
                HubButton(onClick = {
                    onDismissHomePrompt()
                    onOpenHomeSettings()
                }) { Text(I18n.t(context, "launcher.home.confirm", "去选择"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
            },
            dismissButton = {
                HubTextButton(onClick = onDismissHomePrompt) { Text(I18n.t(context, "launcher.home.dismiss", "暂时不要"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
            }
        )
    }

}
