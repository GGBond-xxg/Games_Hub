package com.bond.md3elauncher

import androidx.core.net.toUri
import androidx.core.graphics.scale
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.Toast
import com.bond.md3elauncher.i18n.I18n
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.bond.md3elauncher.data.GameItem
import com.bond.md3elauncher.data.InstalledApp
import com.bond.md3elauncher.data.ItemOverride
import com.bond.md3elauncher.data.LandscapeMode
import com.bond.md3elauncher.data.LauncherLayoutMode
import com.bond.md3elauncher.data.LauncherStore
import com.bond.md3elauncher.data.PlatformConfig
import com.bond.md3elauncher.data.PlatformKind
import com.bond.md3elauncher.data.ScraperSettings
import com.bond.md3elauncher.data.SafeMarginSettings
import com.bond.md3elauncher.data.ThemeColor
import com.bond.md3elauncher.data.ThemeMode
import com.bond.md3elauncher.io.RomScanner
import com.bond.md3elauncher.system.AndroidAppRepository
import com.bond.md3elauncher.system.ExternalLauncher
import com.bond.md3elauncher.emulator.InternalEmulators
import com.bond.md3elauncher.emulator.gba.InternalGbaActivity
import com.bond.md3elauncher.emulator.arcade.InternalArcadeActivity
import com.bond.md3elauncher.emulator.fc.InternalFcActivity
import com.bond.md3elauncher.emulator.md.InternalMdActivity
import com.bond.md3elauncher.emulator.md.Sega8BitSystem
import com.bond.md3elauncher.emulator.n64.InternalN64Activity
import com.bond.md3elauncher.emulator.ps1.InternalPs1Activity
import com.bond.md3elauncher.ui.LauncherApp
import com.bond.md3elauncher.ui.GameHubTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

class MainActivity : ComponentActivity() {
    private lateinit var store: LauncherStore
    private lateinit var scanner: RomScanner
    private lateinit var androidApps: AndroidAppRepository
    private lateinit var externalLauncher: ExternalLauncher

    private var platforms by mutableStateOf<List<PlatformConfig>>(emptyList())
    private var games by mutableStateOf<List<GameItem>>(emptyList())
    private var favorites by mutableStateOf<Set<String>>(emptySet())
    private var recent by mutableStateOf<List<String>>(emptyList())
    private var installedApps by mutableStateOf<List<InstalledApp>>(emptyList())
    private var androidGames by mutableStateOf<Set<String>>(emptySet())
    private var hiddenAndroidGames by mutableStateOf<Set<String>>(emptySet())
    private var hiddenSpace by mutableStateOf(false)
    private val spaceSwitch = com.bond.md3elauncher.ui.SpaceSwitchSequence()
    private var previousTabAction: (() -> Unit)? = null
    private var batchState by mutableStateOf(com.bond.md3elauncher.system.BatchScrapeState())
    private var batchJob: kotlinx.coroutines.Job? = null
    private var itemOverrides by mutableStateOf<Map<String, ItemOverride>>(emptyMap())
    private var landscapeMode by mutableStateOf(LandscapeMode.AUTO)
    private var launcherLayoutMode by mutableStateOf(LauncherLayoutMode.LIST)
    private var themeStyle by mutableStateOf(com.bond.md3elauncher.data.ThemeStyle.M3)
    private var backgroundMotion by mutableStateOf(false)
    private var glassSettings by mutableStateOf(com.bond.md3elauncher.data.GlassSettings())
    private var themeMode by mutableStateOf(ThemeMode.SYSTEM)
    private var useDynamicColor by mutableStateOf(true)
    private var themeColor by mutableStateOf(ThemeColor.PINK)
    private var safeMargins by mutableStateOf(SafeMarginSettings())
    private var scraperSettings by mutableStateOf(ScraperSettings())
    private var tabOrder by mutableStateOf<List<String>>(emptyList())
    private var itemOrders by mutableStateOf<Map<String, List<String>>>(emptyMap())
    private var languageMode by mutableStateOf(I18n.LANG_SYSTEM)
    private var isDefaultHome by mutableStateOf(false)
    private var isScanning by mutableStateOf(false)
    private var isLaunching = false
    private var requestedPlatformId by mutableStateOf<String?>(null)
    private var showHomePrompt by mutableStateOf(false)
    private var pendingFolderPlatformId: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastGbaRelayRequestId: Long = -1L
    private var lastFcRelayRequestId: Long = -1L

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        val platformId = pendingFolderPlatformId ?: return@registerForActivityResult
        pendingFolderPlatformId = null
        if (uri == null) return@registerForActivityResult

        runCatching {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        updatePlatform(platformId) { it.copy(folderUri = uri.toString()) }
        platforms.firstOrNull { it.id == platformId }?.let { scanPlatform(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        store = LauncherStore(this)
        val savedThemeMode = store.loadThemeMode()
        applyApplicationNightMode(if (store.loadThemeStyle() == com.bond.md3elauncher.data.ThemeStyle.MIUIX) ThemeMode.SYSTEM else savedThemeMode)

        super.onCreate(savedInstanceState)
        configureStableWindow()
        enterImmersiveMode()
        scanner = RomScanner(this)
        androidApps = AndroidAppRepository(this)
        externalLauncher = ExternalLauncher(this)

        landscapeMode = store.loadLandscapeMode()
        launcherLayoutMode = store.loadLauncherLayoutMode(defaultLauncherLayoutModeForDevice())
        themeMode = savedThemeMode
        useDynamicColor = store.loadUseDynamicColor()
        themeColor = store.loadThemeColor()
        themeStyle = store.loadThemeStyle()
        glassSettings = store.loadGlassSettings()
        backgroundMotion = store.loadBackgroundMotion()
        safeMargins = store.loadSafeMargins()
        scraperSettings = store.loadScraperSettings()
        tabOrder = store.loadTabOrder()
        itemOrders = store.loadItemOrders()
        languageMode = store.loadLanguageMode()
        I18n.setLanguageOverride(this, languageMode)
        applyLandscapeMode(landscapeMode)
        platforms = store.loadPlatforms()
        games = store.loadGames()
        if (store.recoveredLibrary) Toast.makeText(this, I18n.t(this, "library.recovered", "Some library records were recovered or skipped. Please rescan if games are missing."), Toast.LENGTH_LONG).show()
        favorites = store.loadFavorites()
        recent = store.loadRecent()
        itemOverrides = store.loadItemOverrides()
        installedApps = androidApps.loadLaunchableApps()
        androidGames = store.loadAndroidGames()
        hiddenAndroidGames = store.loadHiddenAndroidGames()
        showHomePrompt = store.shouldShowHomePrompt()
        isDefaultHome = isDefaultHomeLauncher()

        setContent {
            GameHubTheme(themeMode = themeMode, useDynamicColor = useDynamicColor, themeColor = themeColor,
                themeStyle = themeStyle, glassSettings = glassSettings,
                onSetStyle = {
                    themeStyle = it
                    store.saveThemeStyle(it)
                    applyApplicationNightMode(if (it == com.bond.md3elauncher.data.ThemeStyle.MIUIX) ThemeMode.SYSTEM else themeMode)
                },
                onSetGlass = { glassSettings = it.clamped(); store.saveGlassSettings(it) },
                backgroundMotion = backgroundMotion,
                onSetBackgroundMotion = { backgroundMotion = it; store.saveBackgroundMotion(it) }) {
                val space = com.bond.md3elauncher.data.AndroidSpace(hiddenAndroidGames, hiddenSpace)
                key(hiddenSpace) {
                LauncherApp(
                    hiddenSpace = hiddenSpace,
                    availableApps = space.availableApps(installedApps),
                    onReturnToMain = {
                        spaceSwitch.reset()
                        hiddenSpace = false
                    },
                    onPreviousActivation = {
                        val switched = spaceSwitch.press(android.os.SystemClock.elapsedRealtime())
                        if (switched) hiddenSpace = !hiddenSpace
                        switched
                    },
                    onRegisterPreviousAction = { previousTabAction = it },
                    platforms = platforms,
                    requestedPlatformId = requestedPlatformId,
                    onPlatformRequestHandled = { requestedPlatformId = null },
                    games = if (hiddenSpace) emptyList() else games,
                    favorites = favorites,
                    recentIds = recent,
                    installedApps = space.libraryApps(installedApps),
                    itemOverrides = itemOverrides,
                    androidGames = space.taggedKeys(androidGames),
                    landscapeMode = landscapeMode,
                    launcherLayoutMode = launcherLayoutMode,
                    themeMode = themeMode,
                    useDynamicColor = useDynamicColor,
                    themeColor = themeColor,
                    safeMargins = safeMargins,
                    scraperSettings = scraperSettings,
                    tabOrder = tabOrder,
                    itemOrders = if (hiddenSpace) itemOrders.filterKeys { it.startsWith("hidden:") }
                        .mapKeys { it.key.removePrefix("hidden:") } else itemOrders.filterKeys { !it.startsWith("hidden:") },
                    languageMode = languageMode,
                    isScanning = isScanning,
                    showHomePrompt = showHomePrompt && !hiddenSpace,
                    onPickFolder = { platform ->
                        pendingFolderPlatformId = platform.id
                        folderPicker.launch(null)
                    },
                    onSelectEmulator = { platform, app ->
                        updatePlatform(platform.id) {
                            it.copy(emulatorPackage = app.packageName, emulatorName = app.label,
                                launchConfig = if (it.emulatorPackage == app.packageName) it.launchConfig else com.bond.md3elauncher.data.EmulatorLaunchConfig())
                        }
                    },
                    onSaveLaunchConfig = { platform, config ->
                        updatePlatform(platform.id) { it.copy(launchConfig = config) }
                    },
                    onClearEmulator = { platform ->
                        updatePlatform(platform.id) {
                            it.copy(emulatorPackage = null, emulatorName = null, launchConfig = com.bond.md3elauncher.data.EmulatorLaunchConfig())
                        }
                    },
                    onUseInternalEmulator = { platform ->
                        when (platform.kind) {
                            PlatformKind.GBA -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.GBA_PACKAGE,
                                    emulatorName = InternalEmulators.GBA_NAME
                                )
                            }
                            PlatformKind.GB -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.GB_PACKAGE,
                                    emulatorName = InternalEmulators.GB_NAME
                                )
                            }
                            PlatformKind.NES -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.FC_PACKAGE,
                                    emulatorName = InternalEmulators.FC_NAME
                                )
                            }
                            PlatformKind.SFC -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.SFC_PACKAGE,
                                    emulatorName = InternalEmulators.SFC_NAME
                                )
                            }
                            PlatformKind.SMS, PlatformKind.GG, PlatformKind.SG1000 -> updatePlatform(platform.id) {
                                it.copy(emulatorPackage = Sega8BitSystem.fromKind(platform.kind)!!.internalPackage,
                                    emulatorName = null)
                            }
                            PlatformKind.MD -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.MD_PACKAGE,
                                    emulatorName = InternalEmulators.MD_NAME
                                )
                            }
                            PlatformKind.PS1 -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.PS1_PACKAGE,
                                    emulatorName = InternalEmulators.PS1_NAME
                                )
                            }
                            PlatformKind.N64 -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.N64_PACKAGE,
                                    emulatorName = InternalEmulators.N64_NAME
                                )
                            }
                            PlatformKind.ARCADE -> updatePlatform(platform.id) {
                                it.copy(
                                    emulatorPackage = InternalEmulators.ARCADE_PACKAGE,
                                    emulatorName = InternalEmulators.ARCADE_NAME
                                )
                            }
                            else -> Unit
                        }
                    },
                    onScanPlatform = { platform -> scanPlatform(platform) },
                    onRescanAll = { scanAllPlatforms() },
                    onLaunchGame = ::launchCheckedGame,
                    onToggleFavorite = { game ->
                        store.setFavorite(game.id, game.id !in favorites)
                        favorites = store.loadFavorites()
                    },
                    onToggleAndroidFavorite = { app ->
                        val key = "app:${app.packageName}"
                        store.setFavorite(key, key !in favorites)
                        favorites = store.loadFavorites()
                    },
                    onDetectAndroidGames = {
                        val refreshed = withContext(Dispatchers.IO) { androidApps.loadLaunchableApps() }
                        installedApps = refreshed
                        com.bond.md3elauncher.data.AndroidSpace(hiddenAndroidGames, hiddenSpace).availableApps(refreshed)
                    },
                    onAddAndroidGames = { apps ->
                        val keys = apps.map { "app:${it.packageName}" }.toSet()
                        if (hiddenSpace) store.addHiddenAndroidGames(keys) else store.addAndroidGames(keys - hiddenAndroidGames)
                        androidGames = store.loadAndroidGames()
                        hiddenAndroidGames = store.loadHiddenAndroidGames()
                    },
                    onToggleAndroidGame = { app ->
                        val key = "app:${app.packageName}"
                        if (hiddenSpace) store.setHiddenAndroidGame(key, key !in hiddenAndroidGames)
                        else if (key !in hiddenAndroidGames) store.setAndroidGame(key, key !in androidGames)
                        androidGames = store.loadAndroidGames()
                        hiddenAndroidGames = store.loadHiddenAndroidGames()
                    },
                    batchState = batchState,
                    onStartBatch = ::startBatchScrape,
                    onCancelBatch = {
                        batchState = batchState.copy(cancelling = true, messageKey = "batch.cancelling")
                        batchJob?.cancel()
                    },
                    onSaveMetadata = { key, metadata ->
                        val old = store.loadItemOverrides()[key] ?: ItemOverride(key)
                        store.saveItemOverride(old.copy(metadata = metadata.cleaned()))
                        itemOverrides = store.loadItemOverrides()
                    },
                    onSaveItemOverride = { key, title, previewImageUriString, gridImageUriString ->
                        saveItemOverride(
                            key = key,
                            title = title,
                            previewImageUriString = previewImageUriString,
                            gridImageUriString = gridImageUriString
                        )
                    },
                    onLaunchAndroidApp = { app ->
                        externalLauncher.launchAndroidApp(app.packageName)
                        store.pushRecent("app:${app.packageName}")
                        recent = store.loadRecent()
                        itemOrders = store.loadItemOrders()
                    },
                    onRefreshInstalledApps = {
                        lifecycleScope.launch {
                            val refreshedApps = withContext(Dispatchers.IO) {
                                androidApps.loadLaunchableApps()
                            }
                            installedApps = refreshedApps
                        }
                    },
                    onOpenHomeSettings = { externalLauncher.openHomeSettings() },
                    onSetLandscapeMode = { mode ->
                        landscapeMode = mode
                        store.saveLandscapeMode(mode)
                        applyLandscapeMode(mode)
                    },
                    onSetLauncherLayoutMode = { mode ->
                        launcherLayoutMode = mode
                        store.saveLauncherLayoutMode(mode)
                    },
                    onSetThemeMode = { mode ->
                        themeMode = mode
                        store.saveThemeMode(mode)
                        applyApplicationNightMode(mode)
                    },
                    onSetDynamicColor = { enabled ->
                        useDynamicColor = enabled
                        store.saveUseDynamicColor(enabled)
                    },
                    onSetThemeColor = { color ->
                        themeColor = color
                        store.saveThemeColor(color)
                    },
                    onSetSafeMargins = { settings ->
                        val clean = settings.clamped()
                        safeMargins = clean
                        store.saveSafeMargins(clean)
                    },
                    onSaveScraperSettings = { settings ->
                        scraperSettings = settings
                        store.saveScraperSettings(settings)
                    },
                    onSaveTabOrder = { order ->
                        tabOrder = order
                        store.saveTabOrder(order)
                    },
                    onSaveItemOrder = { scope, order ->
                        store.saveItemOrder(if (hiddenSpace) "hidden:$scope" else scope, order)
                        itemOrders = store.loadItemOrders()
                    },
                    onSetLanguageMode = { mode ->
                        languageMode = mode
                        store.saveLanguageMode(mode)
                        I18n.setLanguageOverride(this, mode)
                    },
                    isDefaultHome = isDefaultHome,
                    onExitApp = { finish() },
                    onDismissHomePrompt = {
                        store.markHomePromptDone()
                        showHomePrompt = false
                    }
                )
                }
            }
        }

        handleGbaColdRestartRelay(intent)
        handleFcColdRestartRelay(intent)
    }

    private fun applyApplicationNightMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val nightMode = when (mode) {
                ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            }
            runCatching {
                (getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)?.setApplicationNightMode(nightMode)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleGbaColdRestartRelay(intent)
        handleFcColdRestartRelay(intent)
    }

    private fun handleGbaColdRestartRelay(source: Intent?) {
        if (source?.action != ACTION_GBA_COLD_RESTART_RELAY) return
        val requestId = source.getLongExtra(EXTRA_GBA_RELAY_REQUEST_ID, System.currentTimeMillis())
        if (requestId == lastGbaRelayRequestId) return
        lastGbaRelayRequestId = requestId

        val launch = Intent(this, InternalGbaActivity::class.java).apply {
            putExtras(source)
            action = null
            addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        // v48：重启请求由主进程接管。等待旧 :internal_gba 进程完成自杀后，再打开新的 GBA Activity，
        // 避免 v47 中“新 Activity 也在同一进程里被一起 kill，关闭后游戏直接退出”的问题。
        mainHandler.postDelayed({
            if (!isFinishing && !isDestroyed) {
                startActivity(launch)
                overridePendingTransition(0, 0)
            }
        }, 900L)
    }


    private fun handleFcColdRestartRelay(source: Intent?) {
        if (source?.action != ACTION_FC_COLD_RESTART_RELAY) return
        val requestId = source.getLongExtra(EXTRA_FC_RELAY_REQUEST_ID, System.currentTimeMillis())
        if (requestId == lastFcRelayRequestId) return
        lastFcRelayRequestId = requestId

        val activityClass = when (source.getStringExtra(InternalFcActivity.EXTRA_CORE_FILE_NAME)) {
            InternalFcActivity.GENESIS_PLUS_GX_CORE_FILE_NAME -> InternalMdActivity::class.java
            InternalFcActivity.PCSX_REARMED_CORE_FILE_NAME -> InternalPs1Activity::class.java
            InternalFcActivity.MUPEN64PLUS_NEXT_GLES2_CORE_FILE_NAME,
            InternalFcActivity.MUPEN64PLUS_NEXT_GLES3_CORE_FILE_NAME -> InternalN64Activity::class.java
            InternalFcActivity.MAME2003_PLUS_CORE_FILE_NAME -> InternalArcadeActivity::class.java
            else -> InternalFcActivity::class.java
        }
        val launch = Intent(this, activityClass).apply {
            putExtras(source)
            action = null
            addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
        }
        mainHandler.postDelayed({
            if (!isFinishing && !isDestroyed) {
                startActivity(launch)
                overridePendingTransition(0, 0)
            }
        }, 900L)
    }

    private fun launchCheckedGame(game: GameItem) {
        if (isLaunching) return
        val platform = platforms.firstOrNull { it.id == game.platformId } ?: return
        isLaunching = true
        lifecycleScope.launch {
            try {
                val issue = withContext(Dispatchers.IO) { com.bond.md3elauncher.system.LaunchPreflight.check(this@MainActivity, game, platform) }
                if (issue != null) {
                    android.app.AlertDialog.Builder(this@MainActivity)
                        .setTitle(I18n.t(this@MainActivity, "launch.check.title", "Cannot launch yet"))
                        .setMessage(I18n.t(this@MainActivity, issue, issue))
                        .setPositiveButton(I18n.t(this@MainActivity, "launch.check.settings", "Platform settings")) { _, _ -> requestedPlatformId = platform.id }
                        .setNegativeButton(I18n.t(this@MainActivity, "common.cancel", "Cancel"), null)
                        .show()
                    return@launch
                }
                when {
                    InternalEmulators.usesInternalGbaCore(platform) -> launchInternalGba(game, platform.kind)
                    InternalEmulators.usesInternalFc(platform) -> launchInternalFc(game)
                    InternalEmulators.usesInternalSfc(platform) -> launchInternalSfc(game)
                    InternalEmulators.usesInternalMd(platform) -> launchInternalMd(game)
                    InternalEmulators.usesInternalSega8Bit(platform) -> launchInternalMd(game, Sega8BitSystem.fromKind(platform.kind))
                    InternalEmulators.usesInternalPs1(platform) -> launchInternalPs1(game)
                    InternalEmulators.usesInternalN64(platform) -> launchInternalN64(game)
                    InternalEmulators.usesInternalArcade(platform) -> launchInternalArcade(game)
                    else -> if (!externalLauncher.launchGame(game, platform)) return@launch
                }
                store.pushRecent(game.id)
                recent = store.loadRecent()
                itemOrders = store.loadItemOrders()
            } finally { isLaunching = false }
        }
    }

    private fun launchInternalGba(game: GameItem, platformKind: PlatformKind = PlatformKind.GBA) {
        val platformLabel = if (platformKind == PlatformKind.GB) "GB/GBC" else "GBA"
        val intent = Intent(this, InternalGbaActivity::class.java).apply {
            putExtra(InternalGbaActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalGbaActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalGbaActivity.EXTRA_TITLE, game.title)
            putExtra(InternalGbaActivity.EXTRA_PLATFORM_LABEL, platformLabel)
        }
        startActivity(intent)
    }

    private fun launchInternalFc(game: GameItem) {
        val intent = Intent(this, InternalFcActivity::class.java).apply {
            putExtra(InternalFcActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalFcActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalFcActivity.EXTRA_TITLE, game.title)
            putExtra(InternalFcActivity.EXTRA_PLATFORM_LABEL, "FC/NES")
        }
        startActivity(intent)
    }

    private fun launchInternalSfc(game: GameItem) {
        val intent = Intent(this, InternalFcActivity::class.java).apply {
            putExtra(InternalFcActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalFcActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalFcActivity.EXTRA_TITLE, game.title)
            putExtra(InternalFcActivity.EXTRA_PLATFORM_LABEL, "SFC/SNES")
            putExtra(InternalFcActivity.EXTRA_CORE_FILE_NAME, InternalFcActivity.SNES9X_CORE_FILE_NAME)
        }
        startActivity(intent)
    }

    private fun launchInternalMd(game: GameItem, sega8: Sega8BitSystem? = null) {
        val intent = Intent(this, InternalMdActivity::class.java).apply {
            putExtra(InternalFcActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalFcActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalFcActivity.EXTRA_TITLE, game.title)
            putExtra(InternalFcActivity.EXTRA_PLATFORM_LABEL, sega8?.kind?.title ?: "MD/Genesis")
            sega8?.let { putExtra(Sega8BitSystem.EXTRA_SYSTEM, it.kind.name) }
            putExtra(InternalFcActivity.EXTRA_CORE_FILE_NAME, InternalFcActivity.GENESIS_PLUS_GX_CORE_FILE_NAME)
        }
        startActivity(intent)
    }

    private fun launchInternalPs1(game: GameItem) {
        val intent = Intent(this, InternalPs1Activity::class.java).apply {
            putExtra(InternalFcActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalFcActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalFcActivity.EXTRA_TITLE, game.title)
            putExtra(InternalFcActivity.EXTRA_PLATFORM_LABEL, "PS1")
            putExtra(InternalFcActivity.EXTRA_CORE_FILE_NAME, InternalFcActivity.PCSX_REARMED_CORE_FILE_NAME)
        }
        startActivity(intent)
    }

    private fun launchInternalN64(game: GameItem) {
        val intent = Intent(this, InternalN64Activity::class.java).apply {
            putExtra(InternalFcActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalFcActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalFcActivity.EXTRA_TITLE, game.title)
            putExtra(InternalFcActivity.EXTRA_PLATFORM_LABEL, "N64")
            putExtra(InternalFcActivity.EXTRA_CORE_FILE_NAME, InternalFcActivity.MUPEN64PLUS_NEXT_GLES3_CORE_FILE_NAME)
        }
        startActivity(intent)
    }

    private fun launchInternalArcade(game: GameItem) {
        val intent = Intent(this, InternalArcadeActivity::class.java).apply {
            putExtra(InternalFcActivity.EXTRA_ROM_URI, game.uri)
            putExtra(InternalFcActivity.EXTRA_FILE_NAME, game.fileName)
            putExtra(InternalFcActivity.EXTRA_TITLE, game.title)
            putExtra(InternalFcActivity.EXTRA_PLATFORM_LABEL, "Arcade")
            putExtra(InternalFcActivity.EXTRA_CORE_FILE_NAME, InternalFcActivity.MAME2003_PLUS_CORE_FILE_NAME)
        }
        startActivity(intent)
    }

    override fun onPause() {
        spaceSwitch.reset()
        super.onPause()
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.keyCode == android.view.KeyEvent.KEYCODE_BUTTON_L1) {
            previousTabAction?.let { previous ->
                if (event.action == android.view.KeyEvent.ACTION_UP && !event.isCanceled) previous()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        isDefaultHome = isDefaultHomeLauncher()
        configureStableWindow()
        enterImmersiveMode()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enterImmersiveMode()
    }

    private fun configureStableWindow() {
        runCatching {
            // Do not resize the launcher when the keyboard or transient system bars appear.
            // This keeps the bottom key hints and list layout from jumping while search/edit fields are focused.
            window.setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING or
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
            }
        }
    }

    private fun enterImmersiveMode() {
        runCatching {
            window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.let { controller ->
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            }
        }
    }

    private fun isDefaultHomeLauncher(): Boolean {
        return runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            @Suppress("DEPRECATION")
            val resolveInfo = packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName == packageName
        }.getOrDefault(false)
    }

    private fun applyLandscapeMode(mode: LandscapeMode) {
        requestedOrientation = when (mode) {
            LandscapeMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            LandscapeMode.LEFT -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            LandscapeMode.RIGHT -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        }
    }

    private fun updatePlatform(platformId: String, mapper: (PlatformConfig) -> PlatformConfig) {
        platforms = platforms.map { if (it.id == platformId) mapper(it) else it }
        store.savePlatforms(platforms)
    }

    private fun scanPlatform(platform: PlatformConfig) {
        if (isScanning) return
        if (platform.folderUri.isNullOrBlank()) return
        lifecycleScope.launch {
            isScanning = true
            try {
                val scanned = withContext(Dispatchers.IO) { scanner.scan(platform) }
                com.bond.md3elauncher.ui.clearLauncherImageCache()
                val nextGames = games.filterNot { it.platformId == platform.id } + scanned
                games = nextGames.sortedWith(compareBy<GameItem> { it.platformTitle }.thenBy { it.title })
                withContext(Dispatchers.IO) { store.saveGames(games) }
                updatePlatform(platform.id) {
                    it.copy(gameCount = scanned.size, lastScanAt = System.currentTimeMillis())
                }
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                Toast.makeText(this@MainActivity, I18n.t(this@MainActivity, "toast.scan_preserved", "Scan failed. Your library was kept. Re-select the ROM folder in platform settings and try again."), Toast.LENGTH_LONG).show()
            } finally {
                isScanning = false
            }
        }
    }

    private fun scanAllPlatforms() {
        if (isScanning) return
        lifecycleScope.launch {
            isScanning = true
            try {
                val scanTargets = platforms.filter { !it.folderUri.isNullOrBlank() }
                val scannedPairs = withContext(Dispatchers.IO) {
                    scanTargets.associate { it.id to scanner.scan(it) }
                }
                com.bond.md3elauncher.ui.clearLauncherImageCache()
                val untouched = games.filterNot { it.platformId in scannedPairs.keys }
                games = (untouched + scannedPairs.values.flatten())
                    .sortedWith(compareBy<GameItem> { it.platformTitle }.thenBy { it.title })
                withContext(Dispatchers.IO) { store.saveGames(games) }
                val now = System.currentTimeMillis()
                platforms = platforms.map { p ->
                    scannedPairs[p.id]?.let { p.copy(gameCount = it.size, lastScanAt = now) } ?: p
                }
                store.savePlatforms(platforms)
            } catch (error: Exception) {
                if (error is kotlinx.coroutines.CancellationException) throw error
                Toast.makeText(this@MainActivity, I18n.t(this@MainActivity, "toast.scan_preserved", "Scan failed. Your library was kept. Re-select the ROM folder in platform settings and try again."), Toast.LENGTH_LONG).show()
            } finally {
                isScanning = false
            }
        }
    }


    private fun defaultLauncherLayoutModeForDevice(): LauncherLayoutMode {
        // smallestScreenWidthDp remains stable in landscape and avoids treating wide phones as tablets.
        return if (resources.configuration.smallestScreenWidthDp >= 600) {
            LauncherLayoutMode.GRID
        } else {
            LauncherLayoutMode.LIST
        }
    }

    private fun startBatchScrape(platform: PlatformConfig) {
        if (batchJob?.isActive == true || isScanning) return
        val settings = scraperSettings
        val language = if (I18n.languageFor(this).startsWith("zh")) "zh" else "en"
        val queue = games.filter { it.platformId == platform.id && com.bond.md3elauncher.system.ScrapeNeeds.forGame(it, itemOverrides[it.id]).any }
        batchState = com.bond.md3elauncher.system.BatchScrapeState(platform.id, running = true, total = queue.size, messageKey = "batch.running")
        batchJob = lifecycleScope.launch {
            val scraper = com.bond.md3elauncher.system.GameScraper(this@MainActivity)
            try {
                for (game in queue) {
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    batchState = batchState.copy(currentTitle = game.title)
                    try {
                        val needs = com.bond.md3elauncher.system.ScrapeNeeds.forGame(game, itemOverrides[game.id])
                        val result = scraper.scrape(game, needs, settings, language)
                        val old = store.loadItemOverrides()[game.id] ?: ItemOverride(game.id)
                        // Re-read after network work: manual edits made while scraping always win.
                        val currentGame = games.firstOrNull { it.id == game.id }
                        val nowNeeds = currentGame?.let { com.bond.md3elauncher.system.ScrapeNeeds.forGame(it, old) }
                        val next = old.copy(
                            gridImagePath = if (nowNeeds?.cover == true) result.cover ?: old.gridImagePath else old.gridImagePath,
                            previewImagePath = if (nowNeeds?.screenshot == true) result.screenshot ?: old.previewImagePath else old.previewImagePath,
                            metadata = if (currentGame != null) old.metadata.fillMissing(result.metadata) else old.metadata
                        )
                        if (result.cover != next.gridImagePath) result.cover?.let { File(it).delete() }
                        if (result.screenshot != next.previewImagePath) result.screenshot?.let { File(it).delete() }
                        if (next != old) {
                            store.saveItemOverride(next)
                            itemOverrides = store.loadItemOverrides()
                            batchState = batchState.copy(updated = batchState.updated + 1)
                        } else batchState = batchState.copy(unmatched = batchState.unmatched + 1)
                    } catch (cancel: kotlinx.coroutines.CancellationException) { throw cancel }
                    catch (failure: com.bond.md3elauncher.system.ScrapeHttpFailure) {
                        batchState = batchState.copy(failed = batchState.failed + 1)
                        if (failure.status in setOf(401, 403, 429, 430, 431)) {
                            batchState = batchState.copy(messageKey = "batch.service_stop")
                            return@launch
                        }
                    } catch (_: Exception) { batchState = batchState.copy(failed = batchState.failed + 1) }
                    batchState = batchState.copy(completed = batchState.completed + 1)
                    kotlinx.coroutines.delay(500)
                }
                batchState = batchState.copy(messageKey = "batch.done")
            } catch (_: kotlinx.coroutines.CancellationException) {
                batchState = batchState.copy(messageKey = "batch.cancelled")
            } finally {
                batchState = batchState.copy(running = false, cancelling = false, currentTitle = "")
            }
        }
    }

    private fun saveItemOverride(
        key: String,
        title: String,
        previewImageUriString: String?,
        gridImageUriString: String?
    ) {
        lifecycleScope.launch {
            val old = itemOverrides[key]
            val nextPaths = withContext(Dispatchers.IO) {
                val previewPath = when {
                    previewImageUriString == "__REMOVE__" -> null
                    !previewImageUriString.isNullOrBlank() ->
                        saveOverrideImage("${key}_preview", (previewImageUriString).toUri()) ?: old?.previewImagePath
                    else -> old?.previewImagePath
                }
                val gridPath = when {
                    gridImageUriString == "__REMOVE__" -> null
                    !gridImageUriString.isNullOrBlank() ->
                        saveOverrideImage("${key}_grid", (gridImageUriString).toUri()) ?: old?.gridImagePath
                    else -> old?.gridImagePath
                }
                previewPath to gridPath
            }
            store.saveItemOverride(
                ItemOverride(
                    key = key,
                    title = title.trim().takeIf { it.isNotBlank() },
                    previewImagePath = nextPaths.first,
                    gridImagePath = nextPaths.second,
                    metadata = store.loadItemOverrides()[key]?.metadata ?: com.bond.md3elauncher.data.GameMetadata()
                )
            )
            itemOverrides = store.loadItemOverrides()
        }
    }

    private fun saveOverrideImage(key: String, uri: Uri): String? {
        return runCatching {
            val bitmap = if (uri.scheme == "file") {
                BitmapFactory.decodeFile(uri.path)
            } else {
                contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            } ?: return@runCatching null

            val maxSide = 384f
            val scale = min(maxSide / bitmap.width.coerceAtLeast(1), maxSide / bitmap.height.coerceAtLeast(1)).coerceAtMost(1f)
            val targetWidth = (bitmap.width * scale).toInt().coerceAtLeast(1)
            val targetHeight = (bitmap.height * scale).toInt().coerceAtLeast(1)
            val scaled = if (targetWidth != bitmap.width || targetHeight != bitmap.height) {
                bitmap.scale(targetWidth, targetHeight, true)
            } else {
                bitmap
            }

            val dir = File(filesDir, "custom_icons")
            if (!dir.exists()) dir.mkdirs()
            val safeName = key.map { ch ->
                if (ch.isLetterOrDigit() || ch == '_' || ch == '-' || ch == '.') ch else '_'
            }.joinToString("").take(96)
            val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }
    companion object {
        const val ACTION_GBA_COLD_RESTART_RELAY = "com.bond.md3elauncher.action.GBA_COLD_RESTART_RELAY"
        const val EXTRA_GBA_RELAY_REQUEST_ID = "gba_relay_request_id"
        const val ACTION_FC_COLD_RESTART_RELAY = "com.bond.md3elauncher.action.FC_COLD_RESTART_RELAY"
        const val EXTRA_FC_RELAY_REQUEST_ID = "fc_relay_request_id"
    }

}
