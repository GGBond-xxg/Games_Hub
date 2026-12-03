package com.bond.md3elauncher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bond.md3elauncher.data.InstalledApp
import com.bond.md3elauncher.data.LandscapeMode
import com.bond.md3elauncher.data.PlatformConfig
import com.bond.md3elauncher.data.PlatformKind
import com.bond.md3elauncher.data.ScraperSettings
import com.bond.md3elauncher.data.SafeMarginSettings
import com.bond.md3elauncher.data.ThemeColor
import com.bond.md3elauncher.data.ThemeMode
import com.bond.md3elauncher.data.ThemeStyle
import com.bond.md3elauncher.emulator.ControllerShortcutAction
import com.bond.md3elauncher.emulator.ControllerShortcutSettings
import com.bond.md3elauncher.emulator.InternalEmulators
import com.bond.md3elauncher.emulator.fc.FcExternalEmulatorProfiles
import com.bond.md3elauncher.i18n.I18n
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun SettingsBeaconScreen(
    platforms: List<PlatformConfig>,
    installedApps: List<InstalledApp>,
    favorites: Set<String>,
    androidGames: Set<String>,
    landscapeMode: LandscapeMode,
    themeMode: ThemeMode,
    useDynamicColor: Boolean,
    themeColor: ThemeColor,
    safeMargins: SafeMarginSettings,
    scraperSettings: ScraperSettings,
    tabOrder: List<String>,
    languageMode: String,
    isScanning: Boolean,
    onOpenPlatform: (PlatformConfig) -> Unit,
    onOpenAndroid: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onRescanAll: () -> Unit,
    onSetLandscapeMode: (LandscapeMode) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetThemeColor: (ThemeColor) -> Unit,
    onSetSafeMargins: (SafeMarginSettings) -> Unit,
    onSaveScraperSettings: (ScraperSettings) -> Unit,
    onSaveTabOrder: (List<String>) -> Unit,
    onSetLanguageMode: (String) -> Unit,
    onLaunchSelectedChange: ((() -> Unit)?) -> Unit,
    onControllerShortcutCaptureHandlerChange: (((AndroidKeyEvent) -> Boolean)?) -> Unit
) {
    val context = LocalContext.current
    var showDeferredSections by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        onLaunchSelectedChange(null)
        // 先渲染设置页首屏，再补下面的高级设置，减少第一次点设置的卡顿感。
        showDeferredSections = true
    }
    var showEmulatorManager by rememberSaveable { mutableStateOf(false) }
    var showControllerShortcuts by rememberSaveable { mutableStateOf(false) }
    if (showControllerShortcuts) {
        ControllerShortcutSettingsScreen(
            onBack = { showControllerShortcuts = false },
            onCaptureHandlerChange = onControllerShortcutCaptureHandlerChange
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "platformManager") {
            SettingSection(title = I18n.t(context, "settings.title.platform_manager", "平台管理")) {
                if (showEmulatorManager) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(I18n.t(context, "settings.title.emulator", "模拟器"), fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.weight(1f))
                        HubFilledTonalButton(onClick = { showEmulatorManager = false }, modifier = Modifier.settingsActionHeight(34.dp)) {
                            Text(I18n.t(context, "common.back", "返回"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    EmulatorManagerRows(
                        tabOrder = tabOrder,
                        platforms = platforms,
                        onOpenPlatform = onOpenPlatform,
                        onSaveTabOrder = onSaveTabOrder
                    )
                } else {
                    PlatformManagerRows(
                        tabOrder = tabOrder,
                        platforms = platforms,
                        installedApps = installedApps,
                        favorites = favorites,
                        androidGames = androidGames,
                        onOpenAndroid = onOpenAndroid,
                        onOpenEmulators = { showEmulatorManager = true },
                        onSaveTabOrder = onSaveTabOrder
                    )
                }
            }
        }

        item(key = "appearance") {
            SettingSection(title = I18n.t(context, "settings.section.appearance", "外观")) {
                ThemeStyleSetting()
                if (LocalThemePreferences.current.style != com.bond.md3elauncher.data.ThemeStyle.MIUIX) {
                ToggleSettingRow(
                    title = I18n.t(context, "settings.appearance.follow_system.title", "跟随系统"),
                    subtitle = if (themeMode == ThemeMode.SYSTEM) I18n.t(context, "settings.appearance.follow_system.subtitle_on", "会跟随系统深色 / 浅色模式自动切换") else I18n.t(context, "settings.appearance.follow_system.subtitle_off", "当前使用手动外观设置"),
                    checked = themeMode == ThemeMode.SYSTEM,
                    onCheckedChange = { enabled -> onSetThemeMode(if (enabled) ThemeMode.SYSTEM else ThemeMode.LIGHT) }
                )
                Spacer(Modifier.height(8.dp))
                ToggleSettingRow(
                    title = I18n.t(context, "settings.appearance.dark_mode.title", "夜间模式"),
                    subtitle = when (themeMode) {
                        ThemeMode.SYSTEM -> I18n.t(context, "settings.appearance.dark_mode.system", "当前由系统外观控制")
                        ThemeMode.DARK -> I18n.t(context, "settings.appearance.dark_mode.dark", "当前使用高对比深色 GameHub 界面")
                        ThemeMode.LIGHT -> I18n.t(context, "settings.appearance.dark_mode.light", "当前使用浅色 GameHub 界面")
                    },
                    checked = themeMode == ThemeMode.DARK,
                    onCheckedChange = { enabled -> onSetThemeMode(if (enabled) ThemeMode.DARK else ThemeMode.LIGHT) }
                )
                Spacer(Modifier.height(8.dp))
                if (LocalThemePreferences.current.style == com.bond.md3elauncher.data.ThemeStyle.M3) {
                ToggleSettingRow(
                    title = I18n.t(context, "settings.appearance.dynamic_color.title", "莫奈主题"),
                    subtitle = I18n.t(context, "settings.appearance.dynamic_color.subtitle", "跟随系统壁纸动态取色，需要 Android 12 或以上。"),
                    checked = useDynamicColor,
                    onCheckedChange = onSetDynamicColor
                )
                if (!useDynamicColor) {
                    Spacer(Modifier.height(12.dp))
                    ThemeColorSetting(
                        themeColor = themeColor,
                        onSetThemeColor = onSetThemeColor
                    )
                }
                }
                }
            }
        }
        item(key = "display") {
            SettingSection(title = I18n.t(context, "settings.section.display", "Display and margins")) {
                Text(I18n.t(context, "settings.appearance.orientation.title", "横屏方向"), fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(localizedLandscapeSubtitle(context, landscapeMode), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HubFilterChip(selected = landscapeMode == LandscapeMode.AUTO, onClick = { onSetLandscapeMode(LandscapeMode.AUTO) }, label = { Text(localizedLandscapeTitle(context, LandscapeMode.AUTO), maxLines = 1, overflow = TextOverflow.Ellipsis) })
                    HubFilterChip(selected = landscapeMode == LandscapeMode.LEFT, onClick = { onSetLandscapeMode(LandscapeMode.LEFT) }, label = { Text(localizedLandscapeTitle(context, LandscapeMode.LEFT), maxLines = 1, overflow = TextOverflow.Ellipsis) })
                    HubFilterChip(selected = landscapeMode == LandscapeMode.RIGHT, onClick = { onSetLandscapeMode(LandscapeMode.RIGHT) }, label = { Text(localizedLandscapeTitle(context, LandscapeMode.RIGHT), maxLines = 1, overflow = TextOverflow.Ellipsis) })
                }
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                SafeMarginSetting(
                    safeMargins = safeMargins,
                    onSetSafeMargins = onSetSafeMargins
                )
            }
        }

        if (showDeferredSections) {
            item(key = "system") {
                SettingSection(title = I18n.t(context, "settings.section.system", "系统")) {
                    LanguageSettingRow(
                        currentMode = languageMode,
                        onSetLanguageMode = onSetLanguageMode
                    )
                    Spacer(Modifier.height(8.dp))
                    ActionSettingRow(title = I18n.t(context, "settings.system.default_home.title", "默认桌面"), subtitle = I18n.t(context, "settings.system.default_home.subtitle", "把本 App 设为系统 Home 桌面。"), buttonText = I18n.t(context, "common.select", "选择"), onClick = onOpenHomeSettings)
                    Spacer(Modifier.height(8.dp))
                    ActionSettingRow(title = I18n.t(context, "settings.system.controller_shortcut.title", "手柄操作"), subtitle = I18n.t(context, "settings.system.controller_shortcut.subtitle", "设置内置模拟器通用快捷键，支持1~3键组合。"), buttonText = I18n.t(context, "settings.system.controller_shortcut.enter", "进入"), onClick = { showControllerShortcuts = true })
                    Spacer(Modifier.height(8.dp))
                    ActionSettingRow(title = I18n.t(context, "settings.system.rescan.title", "重新扫描"), subtitle = if (isScanning) I18n.t(context, "settings.system.rescan.subtitle_scanning", "正在扫描，请稍等。") else I18n.t(context, "settings.system.rescan.subtitle_idle", "重新读取已配置平台的 ROM 文件夹。"), buttonText = I18n.t(context, "settings.system.rescan.button", "扫描全部"), enabled = !isScanning, onClick = onRescanAll)
                }
            }
            item(key = "scraper") {
                ScraperSettingSection(
                    scraperSettings = scraperSettings,
                    onSaveScraperSettings = onSaveScraperSettings
                )
            }

        }
        item(key = "aboutAndBackup") { AboutAndBackupSettings(isScanning) }
    }
}


@Composable
private fun ControllerShortcutSettingsScreen(
    onBack: () -> Unit,
    onCaptureHandlerChange: (((AndroidKeyEvent) -> Boolean)?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(ControllerShortcutSettings.load(context)) }
    var captureAction by remember { mutableStateOf<ControllerShortcutAction?>(null) }
    var captureKeys by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var finishCaptureJob by remember { mutableStateOf<Job?>(null) }
    var conflictText by remember { mutableStateOf<String?>(null) }
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    val shortcutListState = rememberLazyListState()

    fun beginCapture(action: ControllerShortcutAction) {
        finishCaptureJob?.cancel()
        conflictText = null
        captureKeys = emptySet()
        captureAction = action
    }

    fun cancelCapture() {
        finishCaptureJob?.cancel()
        finishCaptureJob = null
        captureAction = null
        captureKeys = emptySet()
        onCaptureHandlerChange(null)
    }

    fun finishCapture() {
        val action = captureAction ?: return
        val keys = ControllerShortcutSettings.normalizeKeys(captureKeys)
        finishCaptureJob?.cancel()
        finishCaptureJob = null
        if (keys.isEmpty()) {
            captureAction = null
            captureKeys = emptySet()
            onCaptureHandlerChange(null)
            return
        }
        val conflict = ControllerShortcutSettings.conflictAction(settings, action, keys)
        if (conflict != null) {
            conflictText = I18n.t(context, "settings.controller.conflict_message", "{combo} 已经被“{action}”使用，请换一个按键组合。", "combo" to ControllerShortcutSettings.comboLabel(keys), "action" to conflict.localizedTitle(context))
            captureAction = null
            captureKeys = emptySet()
            onCaptureHandlerChange(null)
            return
        }
        settings = ControllerShortcutSettings.saveBinding(context, action, keys)
        Toast.makeText(context, I18n.t(context, "settings.controller.changed_toast", "{action} 已改为 {combo}", "action" to action.localizedTitle(context), "combo" to ControllerShortcutSettings.comboLabel(keys)), Toast.LENGTH_SHORT).show()
        captureAction = null
        captureKeys = emptySet()
        onCaptureHandlerChange(null)
    }

    fun scheduleFinishCapture() {
        finishCaptureJob?.cancel()
        finishCaptureJob = scope.launch {
            delay(360L)
            finishCapture()
        }
    }

    fun handleControllerScreenKey(nativeEvent: AndroidKeyEvent): Boolean {
        val action = captureAction
        if (action != null) {
            if (nativeEvent.action == AndroidKeyEvent.ACTION_DOWN) {
                val keyCode = nativeEvent.keyCode
                if (nativeEvent.repeatCount == 0 && ControllerShortcutSettings.isCaptureCandidate(keyCode)) {
                    val next = (captureKeys + keyCode).take(3).toSet()
                    captureKeys = next
                    scheduleFinishCapture()
                }
                return true
            }
            if (nativeEvent.action == AndroidKeyEvent.ACTION_UP) return true
            return true
        }

        val keyCode = nativeEvent.keyCode
        if (nativeEvent.action == AndroidKeyEvent.ACTION_UP) {
            return keyCode == AndroidKeyEvent.KEYCODE_DPAD_UP ||
                keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN ||
                keyCode == AndroidKeyEvent.KEYCODE_BUTTON_A ||
                keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == AndroidKeyEvent.KEYCODE_ENTER ||
                keyCode == AndroidKeyEvent.KEYCODE_BUTTON_B ||
                keyCode == AndroidKeyEvent.KEYCODE_BACK
        }
        if (nativeEvent.action != AndroidKeyEvent.ACTION_DOWN || nativeEvent.repeatCount > 0) return false
        return when (keyCode) {
            AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                selectedIndex = (selectedIndex - 1 + ControllerShortcutSettings.EDITABLE_ACTIONS.size) % ControllerShortcutSettings.EDITABLE_ACTIONS.size
                true
            }
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> {
                selectedIndex = (selectedIndex + 1) % ControllerShortcutSettings.EDITABLE_ACTIONS.size
                true
            }
            AndroidKeyEvent.KEYCODE_BUTTON_A,
            AndroidKeyEvent.KEYCODE_DPAD_CENTER,
            AndroidKeyEvent.KEYCODE_ENTER -> {
                beginCapture(ControllerShortcutSettings.EDITABLE_ACTIONS[selectedIndex])
                true
            }
            AndroidKeyEvent.KEYCODE_BUTTON_B,
            AndroidKeyEvent.KEYCODE_BACK -> {
                onBack()
                true
            }
            else -> false
        }
    }

    LaunchedEffect(captureAction, captureKeys, settings, selectedIndex) {
        onCaptureHandlerChange(::handleControllerScreenKey)
    }

    LaunchedEffect(selectedIndex) {
        // Header 和标题各占一个 LazyColumn item，所以快捷键行从 index 2 开始。
        shortcutListState.animateScrollToItem((selectedIndex + 2).coerceAtLeast(0))
    }

    DisposableEffect(Unit) {
        onDispose {
            finishCaptureJob?.cancel()
            onCaptureHandlerChange(null)
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = shortcutListState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "controllerHeader") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(I18n.t(context, "settings.controller.title", "手柄操作"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    HubTextButton(onClick = onBack) { Text(I18n.t(context, "common.back", "返回"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Text(
                    I18n.t(context, "settings.controller.description", "设置内置模拟器通用快捷键，支持1~3键组合。"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            item(key = "controllerRowsTitle") {
                Text(
                    I18n.t(context, "settings.controller.list_title", "快捷键"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            ControllerShortcutSettings.EDITABLE_ACTIONS.forEachIndexed { index, action ->
                item(key = "controllerAction_${action.name}") {
                    ActionSettingRow(
                        title = action.localizedTitle(context),
                        subtitle = "${action.localizedSubtitle(context)} · ${I18n.t(context, "settings.controller.current_prefix", "当前")}：${ControllerShortcutSettings.comboLabel(settings.keysFor(action))}",
                        buttonText = I18n.t(context, "settings.controller.modify", "修改"),
                        selected = index == selectedIndex,
                        onClick = {
                            selectedIndex = index
                            beginCapture(action)
                        }
                    )
                }
            }

            item(key = "controllerRestore") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
                    HubTextButton(
                        onClick = {
                            settings = ControllerShortcutSettings.resetToDefault(context)
                            Toast.makeText(context, I18n.t(context, "settings.controller.restore_toast", "已恢复默认手柄快捷键"), Toast.LENGTH_SHORT).show()
                        }
                    ) { Text(I18n.t(context, "settings.controller.restore_default", "恢复默认"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }

            item(key = "controllerTips") {
                HubOutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(I18n.t(context, "common.tip", "说明"), fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            I18n.t(context, "settings.controller.default_tip", "默认：快速保存=L1，快速读取=R1，快进=R3，菜单=L2，退出=SELECT+X，连发A=X，连发B=Y。多键组合会优先于单键，例如 SELECT+X 会优先触发退出，不会触发 X 连发。"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val action = captureAction
        if (action != null) {
            HubSurface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.62f),
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(28.dp),
                tonalElevation = 8.dp
            ) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(I18n.t(context, "settings.controller.capture_title", "正在修改：{action}", "action" to action.localizedTitle(context)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (captureKeys.isEmpty()) I18n.t(context, "settings.controller.press_key", "请按下手柄按键") else I18n.t(context, "settings.controller.read_key", "已读取：{combo}", "combo" to ControllerShortcutSettings.comboLabel(captureKeys)),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(I18n.t(context, "settings.controller.capture_hint", "支持同时按 2 个或 3 个按键；停止输入约 360ms 后保存。"), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    HubTextButton(onClick = { cancelCapture() }) { Text(I18n.t(context, "common.cancel", "取消"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }

    val conflict = conflictText
    if (conflict != null) {
        HubAlertDialog(
            onDismissRequest = { conflictText = null },
            title = { Text(I18n.t(context, "settings.controller.conflict_title", "按键冲突"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = { Text(conflict, maxLines = 3, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                HubFilledTonalButton(onClick = { conflictText = null }) { Text(I18n.t(context, "settings.controller.conflict_confirm", "知道了"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        )
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlatformManagerRows(
    tabOrder: List<String>,
    platforms: List<PlatformConfig>,
    installedApps: List<InstalledApp>,
    favorites: Set<String>,
    androidGames: Set<String>,
    onOpenAndroid: () -> Unit,
    onOpenEmulators: () -> Unit,
    onSaveTabOrder: (List<String>) -> Unit
) {
    val context = LocalContext.current
    var sorting by rememberSaveable { mutableStateOf(false) }
    val groups = platformGroupOrder(tabOrder)
    Text(
        if (sorting) I18n.t(context, "settings.platform.sorting_hint", "排序模式：使用上移 / 下移调整；完成后顶部导航会跟随变化。") else I18n.t(context, "settings.platform.normal_hint", "单点进入配置，长按任意一项进入排序。"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(8.dp))
    groups.forEachIndexed { index, group ->
        val title: String
        val subtitle: String
        val icon: androidx.compose.ui.graphics.vector.ImageVector
        val actionText: String
        val openAction: () -> Unit
        when (group) {
            PlatformGroup.EMULATORS -> {
                val emulators = emulatorTabs(tabOrder)
                title = I18n.t(context, "settings.platform.emulators.title", "模拟器")
                subtitle = if (emulators.isEmpty()) {
                    I18n.t(context, "settings.platform.emulators.empty", "未添加模拟器")
                } else {
                    I18n.t(context, "settings.platform.emulators.subtitle", "{names} · {count} 个模拟器", "names" to emulators.joinToString(" / ") { it.localizedLabel(context) }, "count" to emulators.size)
                }
                icon = Icons.Rounded.SportsEsports
                actionText = I18n.t(context, "common.enter", "进入")
                openAction = onOpenEmulators
            }
            PlatformGroup.ANDROID_APPS -> {
                title = I18n.t(context, "settings.platform.android.title", "安卓应用")
                subtitle = I18n.t(context, "settings.platform.android.subtitle", "{apps} 个应用 · 已标记游戏 {games} 个", "apps" to installedApps.size, "games" to androidGames.count { it.startsWith("app:") })
                icon = Icons.Rounded.Apps
                actionText = I18n.t(context, "common.manage", "管理")
                openAction = onOpenAndroid
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = { if (!sorting) openAction() },
                    onLongClick = { sorting = true }
                )
                .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                HubIcon(icon, contentDescription = null)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (sorting) {
                HubTextButton(
                    onClick = {
                        if (index > 0) {
                            val next = groups.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index - 1, moved)
                            onSaveTabOrder(platformGroupOrderKeys(next, tabOrder))
                        }
                    },
                    enabled = index > 0
                ) { Text(I18n.t(context, "common.move_up", "上移"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.width(8.dp))
                HubTextButton(
                    onClick = {
                        if (index < groups.lastIndex) {
                            val next = groups.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index + 1, moved)
                            onSaveTabOrder(platformGroupOrderKeys(next, tabOrder))
                        }
                    },
                    enabled = index < groups.lastIndex
                ) { Text(I18n.t(context, "common.move_down", "下移"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            } else {
                HubFilledTonalButton(onClick = openAction, modifier = Modifier.settingsActionHeight(36.dp)) { Text(actionText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (sorting) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
            HubFilledTonalButton(onClick = { sorting = false }, modifier = Modifier.settingsActionHeight(34.dp)) { Text(I18n.t(context, "common.done_sorting", "完成排序"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}


private fun localizedLandscapeTitle(context: android.content.Context, mode: LandscapeMode): String = when (mode) {
    LandscapeMode.AUTO -> I18n.t(context, "settings.appearance.orientation.auto", "自动")
    LandscapeMode.LEFT -> I18n.t(context, "settings.appearance.orientation.left", "横屏 1")
    LandscapeMode.RIGHT -> I18n.t(context, "settings.appearance.orientation.right", "横屏 2")
}

private fun localizedLandscapeSubtitle(context: android.content.Context, mode: LandscapeMode): String = when (mode) {
    LandscapeMode.AUTO -> I18n.t(context, "settings.appearance.orientation.auto_subtitle", "跟随设备方向，支持左右横屏反转")
    LandscapeMode.LEFT -> I18n.t(context, "settings.appearance.orientation.left_subtitle", "锁定一个横屏方向")
    LandscapeMode.RIGHT -> I18n.t(context, "settings.appearance.orientation.right_subtitle", "锁定反向横屏方向")
}

private enum class PlatformGroup { EMULATORS, ANDROID_APPS }

private fun emulatorTabs(tabOrder: List<String>): List<BeaconTab> =
    normalizedTabOrder(tabOrder).filter { it != BeaconTab.ANDROID }

private fun platformGroupOrder(tabOrder: List<String>): List<PlatformGroup> {
    val order = normalizedTabOrder(tabOrder)
    val androidIndex = order.indexOf(BeaconTab.ANDROID)
    val firstEmulatorIndex = order.indexOfFirst { it != BeaconTab.ANDROID }
    return if (androidIndex >= 0 && firstEmulatorIndex >= 0 && androidIndex < firstEmulatorIndex) {
        listOf(PlatformGroup.ANDROID_APPS, PlatformGroup.EMULATORS)
    } else {
        listOf(PlatformGroup.EMULATORS, PlatformGroup.ANDROID_APPS)
    }
}

private fun platformGroupOrderKeys(groups: List<PlatformGroup>, tabOrder: List<String>): List<String> {
    val emulators = emulatorTabs(tabOrder)
    return groups.flatMap { group ->
        when (group) {
            PlatformGroup.EMULATORS -> emulators.map { it.name }
            PlatformGroup.ANDROID_APPS -> listOf(BeaconTab.ANDROID.name)
        }
    }
}

private fun tabOrderKeysWithEmulators(emulators: List<BeaconTab>, tabOrder: List<String>): List<String> {
    val groups = platformGroupOrder(tabOrder)
    return groups.flatMap { group ->
        when (group) {
            PlatformGroup.EMULATORS -> emulators.map { it.name }
            PlatformGroup.ANDROID_APPS -> listOf(BeaconTab.ANDROID.name)
        }
    }
}


private fun internalEmulatorDisplayName(context: android.content.Context, platform: PlatformConfig): String = when {
    InternalEmulators.usesInternalGb(platform) -> I18n.t(context, "platform.gb.name", "内置 GB/GBC 模拟器")
    InternalEmulators.usesInternalGba(platform) -> I18n.t(context, "platform.gba.name", "内置 GBA 模拟器")
    InternalEmulators.usesInternalSfc(platform) -> I18n.t(context, "platform.sfc.name", "内置 SFC/SNES 模拟器")
    InternalEmulators.usesInternalSega8Bit(platform) -> I18n.t(context, "platform.sega8.name", "Built-in {platform} emulator", "platform" to platform.kind.title)
    InternalEmulators.usesInternalMd(platform) -> I18n.t(context, "platform.md.name", "内置 MD/Genesis 模拟器")
    InternalEmulators.usesInternalPs1(platform) -> I18n.t(context, "platform.ps1.name", "内置 PS1 模拟器")
    InternalEmulators.usesInternalN64(platform) -> I18n.t(context, "platform.n64.name", "内置 N64 模拟器")
    InternalEmulators.usesInternalArcade(platform) -> I18n.t(context, "platform.arcade.name", "内置街机模拟器")
    InternalEmulators.usesInternalFc(platform) -> I18n.t(context, "platform.fc.name", "内置 FC/NES 模拟器")
    else -> platform.emulatorName.orEmpty()
}

private fun platformEmulatorSubtitle(context: android.content.Context, platform: PlatformConfig): String = when {
    InternalEmulators.usesInternal(platform) -> I18n.t(context, "settings.platform.emulator_bound", "{name} · {count} 个游戏", "name" to internalEmulatorDisplayName(context, platform), "count" to platform.gameCount)
    platform.emulatorName.isNullOrBlank() -> I18n.t(context, "settings.platform.emulator_unbound", "未绑定模拟器 · {count} 个游戏", "count" to platform.gameCount)
    else -> I18n.t(context, "settings.platform.emulator_bound", "{name} · {count} 个游戏", "name" to platform.emulatorName, "count" to platform.gameCount)
}

private fun platformHasReadyEmulator(platform: PlatformConfig): Boolean =
    InternalEmulators.usesInternal(platform) || !platform.emulatorPackage.isNullOrBlank()

private fun currentEmulatorLabel(context: android.content.Context, platform: PlatformConfig): String = when {
    InternalEmulators.usesInternal(platform) -> I18n.t(context, "settings.platform.current_emulator", "当前：{name}", "name" to internalEmulatorDisplayName(context, platform))
    platform.emulatorName.isNullOrBlank() -> I18n.t(context, "settings.platform.current_unbound", "当前未绑定模拟器")
    else -> I18n.t(context, "settings.platform.current_emulator", "当前：{name}", "name" to platform.emulatorName)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EmulatorManagerRows(
    tabOrder: List<String>,
    platforms: List<PlatformConfig>,
    onOpenPlatform: (PlatformConfig) -> Unit,
    onSaveTabOrder: (List<String>) -> Unit
) {
    val context = LocalContext.current
    var sorting by rememberSaveable { mutableStateOf(false) }
    var showAdditionalPlatforms by rememberSaveable { mutableStateOf(false) }
    val order = emulatorTabs(tabOrder).filter { tab ->
        tab !in additionalEmulatorTabs || platforms.any {
            it.id == tab.name && (it.folderUri != null || it.emulatorPackage != null)
        }
    }
    Text(
        if (sorting) I18n.t(context, "settings.emulator.sorting_hint", "排序模式：使用上移 / 下移调整模拟器顺序。") else I18n.t(context, "settings.emulator.normal_hint", "单点进入模拟器配置，长按任意一项进入排序。"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(8.dp))

    order.forEachIndexed { index, tab ->
        val platform = when (tab) {
            BeaconTab.PSP -> platforms.firstOrNull { it.kind == PlatformKind.PSP }
            BeaconTab.NS -> platforms.firstOrNull { it.kind == PlatformKind.SWITCH }
            BeaconTab.GBA -> platforms.firstOrNull { it.kind == PlatformKind.GBA }
            BeaconTab.GB -> platforms.firstOrNull { it.kind == PlatformKind.GB }
            BeaconTab.SFC -> platforms.firstOrNull { it.kind == PlatformKind.SFC }
            BeaconTab.NES -> platforms.firstOrNull { it.kind == PlatformKind.NES }
            BeaconTab.MD -> platforms.firstOrNull { it.kind == PlatformKind.MD }
            BeaconTab.PS1 -> platforms.firstOrNull { it.kind == PlatformKind.PS1 }
            BeaconTab.N64 -> platforms.firstOrNull { it.kind == PlatformKind.N64 }
            BeaconTab.ARCADE -> platforms.firstOrNull { it.kind == PlatformKind.ARCADE }
            BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
            BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST,
            BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> platforms.firstOrNull { it.id == tab.name }
            else -> null
        }
        val title = tab.localizedLabel(context)
        val subtitle = platform?.let { platformEmulatorSubtitle(context, it) } ?: I18n.t(context, "settings.platform.not_created", "平台未创建")
        val icon = if (platform?.let { platformHasReadyEmulator(it) } == true) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen
        val openAction: () -> Unit = { platform?.let(onOpenPlatform) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = { if (!sorting) openAction() },
                    onLongClick = { sorting = true }
                )
                .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                HubIcon(icon, contentDescription = null)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (sorting) {
                HubTextButton(
                    onClick = {
                        if (index > 0) {
                            val next = order.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index - 1, moved)
                            onSaveTabOrder(tabOrderKeysWithEmulators(next, tabOrder))
                        }
                    },
                    enabled = index > 0
                ) { Text(I18n.t(context, "common.move_up", "上移"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.width(8.dp))
                HubTextButton(
                    onClick = {
                        if (index < order.lastIndex) {
                            val next = order.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index + 1, moved)
                            onSaveTabOrder(tabOrderKeysWithEmulators(next, tabOrder))
                        }
                    },
                    enabled = index < order.lastIndex
                ) { Text(I18n.t(context, "common.move_down", "下移"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            } else {
                HubFilledTonalButton(onClick = openAction, modifier = Modifier.settingsActionHeight(36.dp)) { Text(I18n.t(context, "common.config", "配置"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    PlatformSettingRow(
        title = I18n.t(context, "settings.emulator.add_other.title", "添加其他"),
        subtitle = I18n.t(context, "settings.emulator.add_other.subtitle", "Configure PS2, DS, 3DS, GameCube, Wii or Dreamcast"),
        actionText = I18n.t(context, "settings.emulator.add_other.action", "Add"),
        icon = Icons.Rounded.AddCircle,
        onClick = { showAdditionalPlatforms = true }
    )

    if (showAdditionalPlatforms) {
        HubAlertDialog(
            onDismissRequest = { showAdditionalPlatforms = false },
            title = { Text(I18n.t(context, "settings.emulator.add_other.title", "添加其他"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column {
                    additionalEmulatorTabs.forEach { tab ->
                        platforms.firstOrNull { it.id == tab.name }?.let { platform ->
                            HubTextButton(
                                onClick = {
                                    showAdditionalPlatforms = false
                                    onOpenPlatform(platform)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(platform.kind.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                HubTextButton(onClick = { showAdditionalPlatforms = false }) {
                    Text(I18n.t(context, "common.cancel", "Cancel"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        )
    }

    if (sorting) {
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
            HubFilledTonalButton(onClick = { sorting = false }, modifier = Modifier.settingsActionHeight(34.dp)) { Text(I18n.t(context, "common.done_sorting", "完成排序"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
private fun PlatformPlaceholderRow(
    title: String,
    subtitle: String,
    actionText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            HubIcon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HubFilledTonalButton(onClick = {}, enabled = false, modifier = Modifier.settingsActionHeight(36.dp)) { Text(actionText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabOrderEditor(
    tabOrder: List<String>,
    onSaveTabOrder: (List<String>) -> Unit
) {
    val context = LocalContext.current
    var sorting by rememberSaveable { mutableStateOf(false) }
    val order = normalizedTabOrder(tabOrder)

    Text(
        if (sorting) I18n.t(context, "settings.tab_order.sorting_hint", "启动顺序：点击上移 / 下移调整，顶部导航会跟随变化。") else I18n.t(context, "settings.tab_order.normal_hint", "启动顺序：长按任一项进入排序。"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(8.dp))
    order.forEachIndexed { index, tab ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = {},
                    onLongClick = { sorting = true }
                )
                .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tab.localizedLabel(context), fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    localizedTabOrderSubtitle(context, tab),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (sorting) {
                HubTextButton(
                    onClick = {
                        if (index > 0) {
                            val next = order.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index - 1, moved)
                            onSaveTabOrder(tabOrderKeys(next))
                        }
                    },
                    enabled = index > 0
                ) { Text(I18n.t(context, "common.move_up", "上移"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.width(8.dp))
                HubTextButton(
                    onClick = {
                        if (index < order.lastIndex) {
                            val next = order.toMutableList()
                            val moved = next.removeAt(index)
                            next.add(index + 1, moved)
                            onSaveTabOrder(tabOrderKeys(next))
                        }
                    },
                    enabled = index < order.lastIndex
                ) { Text(I18n.t(context, "common.move_down", "下移"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    if (sorting) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
            HubFilledTonalButton(onClick = { sorting = false }, modifier = Modifier.settingsActionHeight(34.dp)) { Text(I18n.t(context, "common.done_sorting", "完成排序"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}


private fun localizedTabOrderSubtitle(context: android.content.Context, tab: BeaconTab): String = when (tab) {
    BeaconTab.NS -> I18n.t(context, "settings.tab_order.ns", "NS / Switch 平台入口")
    BeaconTab.PSP -> I18n.t(context, "settings.tab_order.psp", "PSP 平台入口")
    BeaconTab.GBA -> I18n.t(context, "settings.tab_order.gba", "GBA / 内置模拟器平台入口")
    BeaconTab.GB -> I18n.t(context, "settings.tab_order.gb", "GB/GBC / 内置 mGBA 平台入口")
    BeaconTab.SFC -> I18n.t(context, "settings.tab_order.sfc", "SFC/SNES 内置 / 外部模拟器入口")
    BeaconTab.NES -> I18n.t(context, "settings.tab_order.nes", "FC/NES 内置 / 外部模拟器入口")
    BeaconTab.MD -> I18n.t(context, "settings.tab_order.md", "MD/Genesis 内置 / 外部模拟器入口")
    BeaconTab.PS1 -> I18n.t(context, "settings.tab_order.ps1", "PS1 内置 / 外部模拟器入口")
    BeaconTab.N64 -> I18n.t(context, "settings.tab_order.n64", "N64 内置 / 外部模拟器入口")
    BeaconTab.ARCADE -> I18n.t(context, "settings.tab_order.arcade", "街机内置 / 外部模拟器入口")
    BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
    BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST -> I18n.t(context, "settings.tab_order.external", "External emulator platform")
    BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> I18n.t(context, "settings.tab_order.sega8", "Built-in / external Sega emulator")
    BeaconTab.ANDROID -> I18n.t(context, "settings.tab_order.android", "安卓应用入口")
    else -> ""
}

@Composable
private fun OrderedPlatformRows(
    tabOrder: List<String>,
    platforms: List<PlatformConfig>,
    installedApps: List<InstalledApp>,
    favorites: Set<String>,
    androidGames: Set<String>,
    onOpenAndroid: () -> Unit,
    onOpenPlatform: (PlatformConfig) -> Unit
) {
    normalizedTabOrder(tabOrder).forEach { tab ->
        when (tab) {
            BeaconTab.ANDROID -> {
                PlatformSettingRow(
                    title = I18n.t(LocalContext.current, "settings.platform.android.title", "安卓应用"),
                    subtitle = I18n.t(LocalContext.current, "settings.platform.android.subtitle", "{apps} 个应用 · 已标记游戏 {games} 个", "apps" to installedApps.size, "games" to androidGames.count { it.startsWith("app:") }),
                    actionText = I18n.t(LocalContext.current, "common.manage", "管理"),
                    icon = Icons.Rounded.Apps,
                    onClick = onOpenAndroid
                )
                Spacer(Modifier.height(8.dp))
            }
            BeaconTab.NS -> {
                platforms.firstOrNull { it.kind == PlatformKind.SWITCH }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.PSP -> {
                platforms.firstOrNull { it.kind == PlatformKind.PSP }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.GBA -> {
                platforms.firstOrNull { it.kind == PlatformKind.GBA }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.GB -> {
                platforms.firstOrNull { it.kind == PlatformKind.GB }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.SFC -> {
                platforms.firstOrNull { it.kind == PlatformKind.SFC }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.NES -> {
                platforms.firstOrNull { it.kind == PlatformKind.NES }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.MD -> {
                platforms.firstOrNull { it.kind == PlatformKind.MD }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.PS1 -> {
                platforms.firstOrNull { it.kind == PlatformKind.PS1 }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.N64 -> {
                platforms.firstOrNull { it.kind == PlatformKind.N64 }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.ARCADE -> {
                platforms.firstOrNull { it.kind == PlatformKind.ARCADE }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            BeaconTab.PS2, BeaconTab.NDS, BeaconTab.N3DS,
            BeaconTab.GC, BeaconTab.WII, BeaconTab.DREAMCAST,
            BeaconTab.SMS, BeaconTab.GG, BeaconTab.SG1000 -> {
                platforms.firstOrNull { it.id == tab.name }?.let { platform ->
                    PlatformSettingRow(platform = platform, onOpenPlatform = onOpenPlatform)
                    Spacer(Modifier.height(8.dp))
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun SettingSection(title: String, content: @Composable () -> Unit) {
    if (LocalThemePreferences.current.style == com.bond.md3elauncher.data.ThemeStyle.MIUIX) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, modifier = Modifier.padding(start = 16.dp),
                style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.footnote1,
                color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            top.yukonga.miuix.kmp.basic.Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) { content() }
            }
        }
        return
    }
    Column(Modifier.fillMaxWidth()) {
        Text(title, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        HubSurface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) { content() }
        }
    }
}

@Composable
private fun ThemeColorSetting(
    themeColor: ThemeColor,
    onSetThemeColor: (ThemeColor) -> Unit
) {
    val context = LocalContext.current
    Text(
        I18n.t(context, "settings.appearance.theme_color.title", "主题色"),
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(4.dp))
    Text(
        I18n.t(context, "settings.appearance.theme_color.subtitle", "选择关闭莫奈主题时使用的颜色"),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeColor.entries.forEach { color ->
            HubFilterChip(
                selected = themeColor == color,
                onClick = { onSetThemeColor(color) },
                leadingIcon = {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(themeColorPreview(color))
                    )
                },
                label = {
                    Text(
                        localizedThemeColorName(context, color),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    }
}

private fun localizedThemeColorName(context: android.content.Context, themeColor: ThemeColor): String = when (themeColor) {
    ThemeColor.PINK -> I18n.t(context, "settings.appearance.theme_color.pink", "粉色")
    ThemeColor.BLUE -> I18n.t(context, "settings.appearance.theme_color.blue", "蓝色")
    ThemeColor.PURPLE -> I18n.t(context, "settings.appearance.theme_color.purple", "紫色")
    ThemeColor.GREEN -> I18n.t(context, "settings.appearance.theme_color.green", "绿色")
    ThemeColor.ORANGE -> I18n.t(context, "settings.appearance.theme_color.orange", "橙色")
}


@Composable
private fun LanguageSettingRow(
    currentMode: String,
    onSetLanguageMode: (String) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            I18n.t(context, "settings.language.title", "语言"),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            I18n.t(context, "settings.language.subtitle", "选择界面语言，系统外语言默认显示英文。"),
            style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            I18n.SUPPORTED_LANGUAGE_MODES.forEach { mode ->
                HubFilterChip(
                    selected = currentMode == mode,
                    onClick = { onSetLanguageMode(mode) },
                    label = {
                        Text(
                            I18n.displayNameForMode(context, mode),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun PlatformSettingRow(platform: PlatformConfig, onOpenPlatform: (PlatformConfig) -> Unit) {
    val context = LocalContext.current
    PlatformSettingRow(
        title = platformDisplayName(platform.kind.title),
        subtitle = platformEmulatorSubtitle(context, platform),
        actionText = I18n.t(context, "common.config", "配置"),
        icon = if (platformHasReadyEmulator(platform)) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
        onClick = { onOpenPlatform(platform) }
    )
}

@Composable
private fun PlatformSettingRow(
    title: String,
    subtitle: String,
    actionText: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            HubIcon(icon, contentDescription = null)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HubFilledTonalButton(onClick = onClick, modifier = Modifier.settingsActionHeight(36.dp)) { Text(actionText, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
private fun SafeMarginSetting(
    safeMargins: SafeMarginSettings,
    onSetSafeMargins: (SafeMarginSettings) -> Unit
) {
    fun setLeft(value: Int) {
        onSetSafeMargins(safeMargins.copy(leftDp = value.coerceIn(SafeMarginSettings.MIN_DP, SafeMarginSettings.MAX_DP)))
    }

    fun setRight(value: Int) {
        onSetSafeMargins(safeMargins.copy(rightDp = value.coerceIn(SafeMarginSettings.MIN_DP, SafeMarginSettings.MAX_DP)))
    }

    val context = LocalContext.current
    Text(I18n.t(context, "settings.safe_margin.title", "左右安全边距"), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(4.dp))
    Text(
        I18n.t(context, "settings.safe_margin.subtitle", "用于避开挖孔屏、圆角或刘海遮挡。默认左右各预留 {dp}dp，可按设备单独微调。", "dp" to SafeMarginSettings.DEFAULT_DP),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(8.dp))
    BoxWithConstraints {
        if (maxWidth >= 640.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SafeMarginAdjustRow(label = I18n.t(context, "settings.safe_margin.left", "左边距"), value = safeMargins.leftDp, onChange = ::setLeft, modifier = Modifier.weight(1f))
                SafeMarginAdjustRow(label = I18n.t(context, "settings.safe_margin.right", "右边距"), value = safeMargins.rightDp, onChange = ::setRight, modifier = Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SafeMarginAdjustRow(label = I18n.t(context, "settings.safe_margin.left", "左边距"), value = safeMargins.leftDp, onChange = ::setLeft)
                SafeMarginAdjustRow(label = I18n.t(context, "settings.safe_margin.right", "右边距"), value = safeMargins.rightDp, onChange = ::setRight)
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HubFilterChip(
            selected = safeMargins.leftDp == SafeMarginSettings.DEFAULT_DP && safeMargins.rightDp == SafeMarginSettings.DEFAULT_DP,
            onClick = { onSetSafeMargins(SafeMarginSettings()) },
            label = { Text(I18n.t(context, "settings.safe_margin.default", "默认预留"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
        HubFilterChip(
            selected = safeMargins.leftDp == 0 && safeMargins.rightDp == 0,
            onClick = { onSetSafeMargins(SafeMarginSettings(leftDp = 0, rightDp = 0)) },
            label = { Text(I18n.t(context, "settings.safe_margin.none", "无边距"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
        HubFilterChip(
            selected = safeMargins.leftDp == 40 && safeMargins.rightDp == 40,
            onClick = { onSetSafeMargins(SafeMarginSettings(leftDp = 40, rightDp = 40)) },
            label = { Text(I18n.t(context, "settings.safe_margin.large_cutout", "大挖孔"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        )
    }
}

@Composable
private fun SafeMarginAdjustRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        HubIconButton(onClick = { onChange(value - 4) }, modifier = Modifier.size(48.dp), enabled = value > SafeMarginSettings.MIN_DP) { Text("−", maxLines = 1) }
        Text("${value}dp", modifier = Modifier.width(52.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        HubIconButton(onClick = { onChange(value + 4) }, modifier = Modifier.size(48.dp), enabled = value < SafeMarginSettings.MAX_DP) { Text("+", maxLines = 1) }
    }
}

@Composable
private fun ToggleSettingRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    if (LocalThemePreferences.current.style == com.bond.md3elauncher.data.ThemeStyle.MIUIX) {
        top.yukonga.miuix.kmp.preference.SwitchPreference(title = title, summary = subtitle,
            modifier = Modifier.semantics { toggleableState = if (checked) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off },
            checked = checked, onCheckedChange = onCheckedChange,
            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 12.dp))
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 56.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        HubSwitch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ActionSettingRow(
    title: String,
    subtitle: String,
    buttonText: String,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    if (LocalThemePreferences.current.style == com.bond.md3elauncher.data.ThemeStyle.MIUIX) {
        top.yukonga.miuix.kmp.basic.BasicComponent(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent),
            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
            enabled = enabled,
            endActions = {
                HubFilledTonalButton(onClick = onClick, enabled = enabled) {
                    Text(buttonText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }) {
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .heightIn(min = 64.dp).padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        HubFilledTonalButton(onClick = onClick, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) {
            Text(buttonText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ScraperSettingSection(
    scraperSettings: ScraperSettings,
    onSaveScraperSettings: (ScraperSettings) -> Unit
) {
    val context = LocalContext.current
    var useLibretro by rememberSaveable(scraperSettings.useLibretro) { mutableStateOf(scraperSettings.useLibretro) }
    var steamGridKey by rememberSaveable(scraperSettings.steamGridDbApiKey) { mutableStateOf(scraperSettings.steamGridDbApiKey) }
    var theGamesDbKey by rememberSaveable(scraperSettings.theGamesDbApiKey) { mutableStateOf(scraperSettings.theGamesDbApiKey) }
    var screenUser by rememberSaveable(scraperSettings.screenScraperUser) { mutableStateOf(scraperSettings.screenScraperUser) }
    var screenPass by rememberSaveable(scraperSettings.screenScraperPassword) { mutableStateOf(scraperSettings.screenScraperPassword) }

    var screenDevId by rememberSaveable(scraperSettings.screenScraperDevId) { mutableStateOf(scraperSettings.screenScraperDevId) }
    var screenDevPass by rememberSaveable(scraperSettings.screenScraperDevPassword) { mutableStateOf(scraperSettings.screenScraperDevPassword) }
    fun saveDraft() = onSaveScraperSettings(ScraperSettings(
        useLibretro = useLibretro, theGamesDbApiKey = theGamesDbKey.trim(), steamGridDbApiKey = steamGridKey.trim(),
        screenScraperUser = screenUser.trim(), screenScraperPassword = screenPass,
        screenScraperDevId = screenDevId.trim(), screenScraperDevPassword = screenDevPass
    ))
    SettingSection(title = I18n.t(context, "settings.section.cover_scraper", "封面刮削")) {
        ToggleSettingRow(
            title = I18n.t(context, "settings.cover.libretro.title", "Libretro 缩略图"),
            subtitle = I18n.t(context, "settings.cover.libretro.subtitle", "免费免 Key，适合 PSP 等复古平台；命名匹配时可直接下载封面。"),
            checked = useLibretro,
            onCheckedChange = { useLibretro = it; saveDraft() }
        )
        Spacer(Modifier.height(8.dp))
        ScraperTextField(onSave = ::saveDraft,
            label = "SteamGridDB API Key",
            value = steamGridKey,
            onValueChange = { steamGridKey = it },
            placeholder = I18n.t(context, "settings.cover.steamgrid.placeholder", "不填写就跳过 SteamGridDB"),
            isSecret = true
        )
        Spacer(Modifier.height(8.dp))
        ScraperTextField(onSave = ::saveDraft,
            label = "TheGamesDB API Key",
            value = theGamesDbKey,
            onValueChange = { theGamesDbKey = it },
            placeholder = I18n.t(context, "settings.cover.tgdb.placeholder", "不填写就跳过 TheGamesDB"),
            isSecret = true
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScraperTextField(onSave = ::saveDraft,
                label = I18n.t(context, "settings.cover.screenscraper.user", "ScreenScraper 账号"),
                value = screenUser,
                onValueChange = { screenUser = it },
                placeholder = I18n.t(context, "settings.cover.optional", "Optional"),
                modifier = Modifier.weight(1f)
            )
            ScraperTextField(onSave = ::saveDraft,
                label = I18n.t(context, "settings.cover.screenscraper.password", "ScreenScraper 密码"),
                value = screenPass,
                onValueChange = { screenPass = it },
                placeholder = I18n.t(context, "settings.cover.optional", "Optional"),
                isSecret = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScraperTextField(onSave = ::saveDraft, label = I18n.t(context, "settings.cover.screenscraper.dev_id", "Developer ID"), value = screenDevId, onValueChange = { screenDevId = it }, placeholder = "", modifier = Modifier.weight(1f))
            ScraperTextField(onSave = ::saveDraft, label = I18n.t(context, "settings.cover.screenscraper.dev_password", "Developer password"), value = screenDevPass, onValueChange = { screenDevPass = it }, placeholder = "", isSecret = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Text(I18n.t(context, "settings.cover.screenscraper.requirements", "ScreenScraper requires your own developer credentials; a user account alone is insufficient."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 4, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Text(
            I18n.t(context, "settings.cover.empty_source_tip", "未填写 Key / 账号的来源会自动跳过；长按游戏进入编辑后，可点“联网搜索封面”。"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
            HubFilledTonalButton(
                onClick = ::saveDraft
            ) { Text(I18n.t(context, "settings.cover.save", "保存刮削设置"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

@Composable
internal fun ScraperTextField(
    onSave: () -> Unit,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isSecret: Boolean = false
) {
    var editing by rememberSaveable(label) { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(editing) {
        if (editing) {
            runCatching { focusRequester.requestFocus() }
        } else {
            focusManager.clearFocus(force = true)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HubOutlinedTextField(
                value = value,
                onValueChange = { if (editing) onValueChange(it) },
                modifier = Modifier
                    .weight(1f).height(56.dp)
                    .focusRequester(focusRequester)
                    .focusProperties { canFocus = editing },
                singleLine = true,
                readOnly = !editing,
                visualTransformation = if (isSecret) PasswordVisualTransformation() else VisualTransformation.None,
                placeholder = { Text(if (editing) placeholder else I18n.t(LocalContext.current, "settings.input.edit_first", "点右侧“编辑”后输入"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(18.dp)
            )
            HubFilledTonalButton(
                onClick = {
                    if (editing) {
                        onSave()
                        editing = false
                        focusManager.clearFocus(force = true)
                    } else {
                        editing = true
                    }
                },
                modifier = Modifier.height(56.dp)
            ) {
                Text(if (editing) I18n.t(LocalContext.current, "settings.input.save", "保存") else I18n.t(LocalContext.current, "settings.input.edit", "编辑"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun PlatformSetupScreen(
    platform: PlatformConfig,
    emulatorApp: InstalledApp?,
    isScanning: Boolean,
    onBack: () -> Unit,
    onPickFolder: () -> Unit,
    onPickEmulator: () -> Unit,
    onClearEmulator: () -> Unit,
    onUseInternalEmulator: () -> Unit,
    onScan: () -> Unit,
    onSaveLaunchConfig: (com.bond.md3elauncher.data.EmulatorLaunchConfig) -> Unit,
    batchState: com.bond.md3elauncher.system.BatchScrapeState,
    onStartBatch: () -> Unit,
    onCancelBatch: () -> Unit
) {
    val context = LocalContext.current
    var showLaunchConfig by rememberSaveable(platform.id) { mutableStateOf(false) }
    if (showLaunchConfig) {
        CustomLaunchSettings(platform, onDismiss = { showLaunchConfig = false }, onSave = onSaveLaunchConfig)
    }
    val hasFolder = !platform.folderUri.isNullOrBlank()
    val usesInternal = InternalEmulators.usesInternal(platform)
    val hasExternalEmulator = !platform.emulatorPackage.isNullOrBlank() && !usesInternal
    val displayApp = emulatorApp ?: InstalledApp(
        label = platform.emulatorName ?: I18n.t(context, "settings.platform.selected_emulator", "已选择的模拟器"),
        packageName = platform.emulatorPackage.orEmpty()
    )

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(I18n.t(context, "settings.platform.setup_title", "{platform} 平台设置", "platform" to platformDisplayName(platform.kind.title)), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            HubTextButton(onClick = onBack) { Text(I18n.t(context, "common.back", "返回"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }

        HubElevatedCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlatformConfigRow(
                    title = I18n.t(context, "settings.platform.rom_folder.title", "ROM 文件夹"),
                    subtitle = if (hasFolder) I18n.t(context, "settings.platform.rom_folder.selected", "已选择 ROM 文件夹 · 支持 {ext}", "ext" to platform.kind.extensions.joinToString { it.uppercase() }) else I18n.t(context, "settings.platform.rom_folder.empty", "还没有选择 ROM 文件夹"),
                    actionText = if (hasFolder) I18n.t(context, "common.change", "更换") else I18n.t(context, "common.select", "选择"),
                    onClick = onPickFolder
                )
                if (InternalEmulators.usesInternal(platform.copy(emulatorPackage = null))) {
                    val internalTitle = when (platform.kind) {
                        PlatformKind.SMS, PlatformKind.GG, PlatformKind.SG1000 -> I18n.t(context, "platform.sega8.name", "Built-in {platform} emulator", "platform" to platform.kind.title)
                        PlatformKind.GB -> I18n.t(context, "platform.gb.name", "内置 GB/GBC 模拟器")
                        PlatformKind.SFC -> I18n.t(context, "platform.sfc.name", "内置 SFC/SNES 模拟器")
                        PlatformKind.MD -> I18n.t(context, "platform.md.name", "内置 MD/Genesis 模拟器")
                        PlatformKind.PS1 -> I18n.t(context, "platform.ps1.name", "内置 PS1 模拟器")
                        PlatformKind.N64 -> I18n.t(context, "platform.n64.name", "内置 N64 模拟器")
                        PlatformKind.ARCADE -> I18n.t(context, "platform.arcade.name", "内置街机模拟器")
                        PlatformKind.NES -> I18n.t(context, "platform.fc.name", "内置 FC/NES 模拟器")
                        else -> I18n.t(context, "platform.gba.name", "内置 GBA 模拟器")
                    }
                    val internalSubtitle = when (platform.kind) {
                        PlatformKind.SMS, PlatformKind.GG, PlatformKind.SG1000 -> I18n.t(context, "settings.platform.internal_sega8.subtitle", "Genesis Plus GX; ROM or ZIP; five save slots and quick save. No BIOS required.")
                        PlatformKind.GB -> I18n.t(context, "settings.platform.internal_gb.subtitle", "复用 mGBA libretro core，支持 .gb / .gbc 和普通 .zip 内 ROM。")
                        PlatformKind.SFC -> I18n.t(context, "settings.platform.internal_sfc.subtitle", "基于 Snes9x libretro core，支持 .sfc / .smc 和普通 .zip 内 ROM。")
                        PlatformKind.MD -> I18n.t(context, "settings.platform.internal_md.subtitle", "基于 Genesis Plus GX libretro core，支持 .md / .gen / .smd 和普通 .zip 内 ROM。")
                        PlatformKind.PS1 -> I18n.t(context, "settings.platform.internal_ps1.subtitle", "基于 PCSX-ReARMed libretro core，使用 HLE BIOS，支持单文件 .chd / .pbp / .iso / .bin。")
                        PlatformKind.N64 -> I18n.t(context, "settings.platform.internal_n64.subtitle", "基于 Mupen64Plus-Next libretro core，自动选择 GLES2/GLES3，支持 .n64 / .v64 / .z64 / .bin 和普通 .zip 内 ROM。")
                        PlatformKind.ARCADE -> I18n.t(context, "settings.platform.internal_arcade.subtitle", "基于 MAME 2003-Plus libretro core，支持完整非合并格式的 .zip 街机 ROM 集。")
                        PlatformKind.NES -> I18n.t(context, "settings.platform.internal_fc.subtitle", "基于 Nestopia libretro core，支持 .nes 和普通 .zip 内 ROM。")
                        else -> I18n.t(context, "settings.platform.internal_gba.subtitle", "默认启动方式，不需要安装外部模拟器。")
                    }
                    PlatformConfigRow(
                        title = internalTitle,
                        subtitle = internalSubtitle,
                        actionText = if (usesInternal) I18n.t(context, "common.using", "使用中") else I18n.t(context, "common.use", "使用"),
                        enabled = !usesInternal,
                        onClick = onUseInternalEmulator
                    )
                }
                PlatformConfigRow(
                    title = I18n.t(context, "settings.platform.external.title", "外部模拟器 App"),
                    subtitle = if (hasExternalEmulator) "${displayApp.label} · ${displayApp.packageName}" else externalEmulatorHelpText(context, platform.kind),
                    actionText = if (hasExternalEmulator) I18n.t(context, "common.change", "更换") else I18n.t(context, "common.select", "选择"),
                    leading = if (hasExternalEmulator) { { AppIcon(app = displayApp, size = 34) } } else null,
                    onClick = onPickEmulator
                )
                if (hasExternalEmulator) {
                    PlatformConfigRow(
                        title = I18n.t(context, "launch.custom.title", "Launch configuration"),
                        subtitle = I18n.t(context, if (platform.launchConfig.enabled) "launch.custom.active" else "launch.custom.automatic", "Automatic"),
                        actionText = I18n.t(context, "common.config", "Configure"),
                        onClick = { showLaunchConfig = true }
                    )
                    PlatformConfigRow(
                        title = I18n.t(context, "settings.platform.clear_external.title", "清除外部模拟器"),
                        subtitle = if (InternalEmulators.usesInternal(platform.copy(emulatorPackage = null))) I18n.t(context, "settings.platform.clear_external.internal_subtitle", "清除后会回到内置模拟器。") else I18n.t(context, "settings.platform.clear_external.subtitle", "只清除绑定关系，不会删除模拟器 App。"),
                        actionText = I18n.t(context, "common.clear", "清除"),
                        onClick = onClearEmulator
                    )
                }
                BatchScrapePanel(platform, batchState, onStartBatch, onCancelBatch, isScanning)
                PlatformConfigRow(
                    title = I18n.t(context, "settings.platform.scan.title", "扫描游戏"),
                    subtitle = I18n.t(context, "settings.platform.scan.subtitle", "{count} 个游戏 · {status}", "count" to platform.gameCount, "status" to if (hasFolder) I18n.t(context, "settings.platform.scan.ready", "读取当前 ROM 文件夹") else I18n.t(context, "settings.platform.scan.need_folder", "请先选择 ROM 文件夹")),
                    actionText = if (isScanning) I18n.t(context, "common.scanning", "扫描中") else I18n.t(context, "common.scan", "扫描"),
                    enabled = hasFolder && !isScanning,
                    onClick = onScan
                )
            }
        }

        HubOutlinedCard(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(I18n.t(context, "common.tip", "提示"), fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    I18n.t(context, "settings.platform.tip", "GBA、GB/GBC 和 FC/NES 默认使用内置模拟器；PSP/FC/NES/GBA/GB/GBC 也可以改用外部模拟器。长按游戏可以自定义显示名称和图标。"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlatformConfigRow(
    title: String,
    subtitle: String,
    actionText: String,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .styleSurface(RoundedCornerShape(16.dp), MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        HubFilledTonalButton(onClick = onClick, enabled = enabled, modifier = Modifier.settingsActionHeight(36.dp)) { Text(actionText, maxLines = 1) }
    }
}

@Composable
internal fun SearchDialog(
    title: String,
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    if (LocalThemePreferences.current.style == com.bond.md3elauncher.data.ThemeStyle.MIUIX) {
        HubAlertDialog(onDismissRequest = onDismiss,
            title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                HubOutlinedTextField(value = query, onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(I18n.t(context, "settings.search.placeholder", "输入名称 / 包名"),
                        maxLines = 1, overflow = TextOverflow.Ellipsis) })
            },
            dismissButton = { HubTextButton(onClick = onClear) {
                Text(I18n.t(context, "common.clear", "清空"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            } },
            confirmButton = { HubButton(onClick = onDismiss) {
                Text(I18n.t(context, "common.done", "完成"), maxLines = 1, overflow = TextOverflow.Ellipsis)
            } })
        return
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        HubSurface(
            modifier = Modifier.fillMaxWidth(0.56f),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp
        ) {
            Column(Modifier.padding(18.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(12.dp))
                HubOutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(I18n.t(context, "settings.search.placeholder", "输入名称 / 包名"), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    shape = RoundedCornerShape(20.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
                    HubTextButton(onClick = onClear) { Text(I18n.t(context, "common.clear", "清空"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    Spacer(Modifier.width(8.dp))
                    HubFilledTonalButton(onClick = onDismiss) { Text(I18n.t(context, "common.done", "完成"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }
}

@Composable
internal fun AppPickerPage(platform: PlatformConfig, apps: List<InstalledApp>, onBack: () -> Unit, onRefresh: () -> Unit, onSelect: (InstalledApp) -> Unit) {
    val context = LocalContext.current
    var query by rememberSaveable(platform.id) { mutableStateOf("") }
    var showAll by rememberSaveable(platform.id) { mutableStateOf(false) }
    var showSearch by rememberSaveable(platform.id) { mutableStateOf(false) }

    val recommendedApps = remember(apps, platform.id) { apps.filter { app -> isRecommendedEmulatorForPlatform(platform, app) } }
    val pickerApps = remember(apps, recommendedApps, query, showAll, platform.id) {
        val base = if (query.isBlank() && !showAll) recommendedApps else apps
        base.filter { app -> query.isBlank() || app.label.contains(query, true) || app.packageName.contains(query, true) }
            .sortedWith(
                compareByDescending<InstalledApp> { isRecommendedEmulatorForPlatform(platform, it) }
                    .thenByDescending { it.isLikelyEmulator }
                    .thenBy { it.label.lowercase() }
            )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    I18n.t(context, "settings.picker.title", "选择 {platform} 模拟器", "platform" to platformDisplayName(platform.kind.title)),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    currentEmulatorLabel(context, platform),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HubTextButton(onClick = onBack) { Text(I18n.t(context, "common.back", "返回"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HubIconButton(onClick = { showSearch = !showSearch }) {
                HubIcon(if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search, contentDescription = I18n.t(context, "settings.picker.search_action", "搜索模拟器"))
            }
            HubFilterChip(selected = !showAll, onClick = { showAll = false }, label = { Text(I18n.t(context, "common.recommended", "推荐"), maxLines = 1, overflow = TextOverflow.Ellipsis) })
            HubFilterChip(selected = showAll, onClick = { showAll = true }, label = { Text(I18n.t(context, "common.all", "全部"), maxLines = 1, overflow = TextOverflow.Ellipsis) })
            HubTextButton(onClick = onRefresh) { Text(I18n.t(context, "settings.picker.refresh", "Refresh apps"), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }

        if (showSearch) {
            Spacer(Modifier.height(8.dp))
            HubOutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(emulatorSearchHint(context, platform), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                shape = RoundedCornerShape(20.dp),
                trailingIcon = {
                    if (query.isNotBlank()) {
                        HubIconButton(onClick = { query = "" }) {
                            HubIcon(Icons.Rounded.Close, contentDescription = I18n.t(context, "common.clear", "清空"))
                        }
                    }
                }
            )
        }

        Spacer(Modifier.height(8.dp))

        if (pickerApps.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(I18n.t(context, "settings.picker.empty", "没有找到推荐模拟器，可以点“全部”或搜索包名。"), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lazyItems(pickerApps, key = { it.packageName }) { app ->
                    PickerAppCard(
                        app = app,
                        recommended = isRecommendedEmulatorForPlatform(platform, app),
                        onClick = { onSelect(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerAppCard(app: InstalledApp, recommended: Boolean, onClick: () -> Unit) {
    HubOutlinedCard(modifier = Modifier.fillMaxWidth().height(84.dp), shape = RoundedCornerShape(18.dp), onClick = onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app = app, size = 40)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(3.dp))
                Text(app.packageName, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (recommended) {
                Spacer(Modifier.width(8.dp))
                if (LocalThemePreferences.current.style == com.bond.md3elauncher.data.ThemeStyle.MIUIX) {
                    top.yukonga.miuix.kmp.basic.Badge(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                        Text(I18n.t(LocalContext.current, "common.recommended", "推荐"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else AssistChip(onClick = {}, label = { Text(I18n.t(LocalContext.current, "common.recommended", "推荐"), maxLines = 1, overflow = TextOverflow.Ellipsis) })
            }
        }
    }
}

private fun emulatorSearchHint(context: android.content.Context, platform: PlatformConfig): String = when (platform.kind) {
    PlatformKind.PSP -> I18n.t(context, "settings.picker.search.psp", "搜索 PPSSPP / Rocket PSP / MYPSP / RetroArch / 包名")
    PlatformKind.SWITCH -> I18n.t(context, "settings.picker.search.switch", "搜索 Yuzu / Suyu / Citron / 包名")
    PlatformKind.GBA -> I18n.t(context, "settings.picker.search.gba", "搜索 My Boy / Pizza Boy / John GBA / GBA.emu / RetroArch / 包名")
    PlatformKind.GB -> I18n.t(context, "settings.picker.search.gb", "搜索 My OldBoy / Pizza Boy C / GBC.emu / RetroArch / 包名")
    PlatformKind.SFC -> I18n.t(context, "settings.picker.search.sfc", "搜索 Snes9x EX+ / SuperRetro16 / RetroArch / 包名")
    PlatformKind.SMS, PlatformKind.GG, PlatformKind.SG1000 -> I18n.t(context, "settings.picker.search.external", "Search emulator name or package")
    PlatformKind.MD -> I18n.t(context, "settings.picker.search.md", "搜索 MD.emu / RetroArch / 包名")
    PlatformKind.PS1 -> I18n.t(context, "settings.picker.search.ps1", "搜索 DuckStation / ePSXe / FPse / RetroArch / 包名")
    PlatformKind.N64 -> I18n.t(context, "settings.picker.search.n64", "搜索 M64Plus FZ / Mupen64Plus / RetroArch / 包名")
    PlatformKind.ARCADE -> I18n.t(context, "settings.picker.search.arcade", "搜索 MAME / RetroArch / FinalBurn / 包名")
    PlatformKind.NES -> I18n.t(context, "settings.picker.search.nes", "搜索 Nes.emu / Nostalgia.NES / RetroArch / 包名")
    PlatformKind.PS2, PlatformKind.NDS, PlatformKind.N3DS,
    PlatformKind.GC, PlatformKind.WII, PlatformKind.DREAMCAST -> I18n.t(context, "settings.picker.search.external", "Search emulator name or package")
}

private fun externalEmulatorHelpText(context: android.content.Context, kind: PlatformKind): String = when (kind) {
    PlatformKind.GBA -> I18n.t(context, "settings.platform.external.help.gba", "可选：改用 My Boy / Pizza Boy / John GBA / RetroArch")
    PlatformKind.GB -> I18n.t(context, "settings.platform.external.help.gb", "可选：改用 My OldBoy / Pizza Boy C / GBC.emu / RetroArch")
    PlatformKind.SFC -> I18n.t(context, "settings.platform.external.help.sfc", "可选：改用 Snes9x EX+ / SuperRetro16 / RetroArch 等 SFC/SNES 外部模拟器")
    PlatformKind.SMS, PlatformKind.GG, PlatformKind.SG1000 -> I18n.t(context, "settings.platform.external.help.other", "Choose an installed emulator. If needed, configure its custom launch parameters.")
    PlatformKind.MD -> I18n.t(context, "settings.platform.external.help.md", "可选：改用 MD.emu / RetroArch 等 MD/Genesis 外部模拟器")
    PlatformKind.PS1 -> I18n.t(context, "settings.platform.external.help.ps1", "可选：改用 DuckStation / ePSXe / FPse / RetroArch 等 PS1 外部模拟器")
    PlatformKind.N64 -> I18n.t(context, "settings.platform.external.help.n64", "可选：改用 M64Plus FZ / Mupen64Plus / RetroArch 等 N64 外部模拟器")
    PlatformKind.ARCADE -> I18n.t(context, "settings.platform.external.help.arcade", "可选：改用 MAME / RetroArch / FinalBurn 等街机外部模拟器")
    PlatformKind.PSP -> I18n.t(context, "settings.platform.external.help.psp", "请选择 PPSSPP / PPSSPP Gold / RetroArch 等 PSP 模拟器")
    PlatformKind.NES -> I18n.t(context, "settings.platform.external.help.nes", "可选：改用 Nes.emu / Nostalgia.NES / RetroArch 等 FC/NES 外部模拟器")
    PlatformKind.SWITCH -> I18n.t(context, "settings.platform.external.help.switch", "请选择 Switch 外部模拟器；本项目不包含 keys / firmware")
    PlatformKind.PS2, PlatformKind.NDS, PlatformKind.N3DS,
    PlatformKind.GC, PlatformKind.WII, PlatformKind.DREAMCAST -> I18n.t(context, "settings.platform.external.help.other", "Choose an installed emulator. If needed, configure its custom launch parameters.")
}

private fun isRecommendedEmulatorForPlatform(platform: PlatformConfig, app: InstalledApp): Boolean {
    val text = (app.label + " " + app.packageName).lowercase()
    if (looksLikeRomDownloader(text)) return false
    val platformKeywords = when (platform.kind) {
        PlatformKind.PSP -> listOf(
            "ppsspp",
            "org.ppsspp.ppsspp",
            "org.ppsspp.ppssppgold",
            "rocket psp",
            "rocketpsp",
            "com.emultech.rocketpsp",
            "enjoy psp",
            "enjoypsp",
            "com.emultech.enjoypsp",
            "mypsp",
            "kr.co.iefriends.mypsp",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.SWITCH -> listOf("yuzu", "suyu", "sudachi", "skyline", "eden", "strato", "uzuy", "citron", "egg ns", "eggns")
        PlatformKind.GBA -> listOf(
            "my boy",
            "myboy",
            "gba",
            "fastemulator",
            "com.fastemulator.gba",
            "pizza boy",
            "pizzaboy",
            "it.dbtecno.pizzaboygba",
            "john gba",
            "johngba",
            "johnemulators",
            "com.johnemulators.johngba",
            "com.johnemulators.johngbalite",
            "gba.emu",
            "gbaemu",
            "com.explusalpha.gbaemu",
            "nostalgia.gba",
            "nostalgiaemulators",
            "mgba",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.GB -> listOf(
            "my oldboy",
            "myoldboy",
            "oldboy",
            "gbc",
            "game boy",
            "gameboy",
            "pizza boy c",
            "pizzaboyc",
            "gbc.emu",
            "gbcemu",
            "com.explusalpha.gbcemu",
            "gambatte",
            "sameboy",
            "mgba",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.SFC -> listOf(
            "snes9x",
            "snes9x ex",
            "snes9x ex+",
            "com.explusalpha.snes9xplus",
            "superretro16",
            "super retro",
            "snes",
            "sfc",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.SMS, PlatformKind.GG, PlatformKind.SG1000 -> listOf("retroarch", "gearsystem", "sms.emu", "md.emu", "mdemu")
        PlatformKind.MD -> listOf(
            "md.emu",
            "mdemu",
            "com.explusalpha.mdemu",
            "genesis",
            "mega drive",
            "megadrive",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.PS1 -> listOf(
            "duckstation",
            "com.github.stenzek.duckstation",
            "epsxe",
            "com.epsxe.epsxe",
            "fpse",
            "pcsx",
            "playstation",
            "psx",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.N64 -> listOf(
            "m64plus",
            "mupen64",
            "n64oid",
            "nintendo 64",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.ARCADE -> listOf(
            "mame",
            "mame4droid",
            "finalburn",
            "fbneo",
            "arcade",
            "retroarch",
            "com.retroarch"
        )
        PlatformKind.NES -> FcExternalEmulatorProfiles.recommendedKeywords
        PlatformKind.PS2 -> listOf("aethersx2", "nethersx2", "play!")
        PlatformKind.NDS -> listOf("drastic", "melonds", "noods", "retroarch")
        PlatformKind.N3DS -> listOf("citra", "lime3ds", "azahar", "mandarine")
        PlatformKind.GC, PlatformKind.WII -> listOf("dolphin")
        PlatformKind.DREAMCAST -> listOf("redream", "flycast", "reicast", "retroarch")
    }
    return platformKeywords.any { it in text }
}

private fun looksLikeRomDownloader(text: String): Boolean = listOf(
    "downloader",
    "download psp",
    "download gba",
    "rom downloader",
    "roms downloader",
    "games downloader",
    "iso games",
    "psp games download",
    "gba games download"
).any { it in text }

// Miuix uses a taller button text style than M3. A fixed compact height clips
// descenders after padding; let its native button grow with the font instead.
@Composable
private fun Modifier.settingsActionHeight(height: Dp): Modifier =
    if (LocalThemePreferences.current.style == ThemeStyle.MIUIX) heightIn(min = height)
    else height(height)
