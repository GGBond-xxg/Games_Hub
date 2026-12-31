package com.bond.md3elauncher.ui

import android.content.pm.ActivityInfo
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.bond.md3elauncher.data.*
import com.bond.md3elauncher.i18n.I18n
import com.bond.md3elauncher.system.BatchScrapeState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Exercises real launcher navigation with fake apps and callbacks; no user library writes. */
@RunWith(Parameterized::class)
class HiddenSpaceUiTest(private val style: ThemeStyle) {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private var hidden by mutableStateOf(false)
    private var membership by mutableStateOf(setOf("app:qa.secret"))
    private var layout by mutableStateOf(LauncherLayoutMode.LIST)
    private var favorites by mutableStateOf(setOf("app:qa.public", "app:qa.secret", "rom-1"))
    private var launched: String? = null
    private var savedOrder: List<String>? = null
    private val sequence = SpaceSwitchSequence()
    private var previousAction: (() -> Unit)? = null
    private val apps = listOf(InstalledApp("Public Game", "qa.public", true), InstalledApp("Secret Game", "qa.secret", true))
    private val rom = GameItem("rom-1", "PSP", "PSP", "Shared ROM", "qa.iso", "iso", "content://qa/rom")
    private fun t(key: String) = I18n.t(compose.activity, key, key)
    private fun logo() = compose.onNodeWithContentDescription(t("launcher.navigation.previous_tab"))
    private fun switchByLogo() {
        if (hidden) {
            if (compose.onAllNodesWithContentDescription(t("space.hidden.games")).fetchSemanticsNodes().isNotEmpty()) {
                compose.onNodeWithContentDescription(t("space.hidden.games")).performClick()
            }
            compose.onNodeWithContentDescription(t("space.hidden.exit")).performClick()
        }
        else repeat(5) { logo().performClick() }
        compose.waitForIdle()
    }

    private fun show() {
        compose.runOnUiThread { compose.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.setContent {
            GameHubTheme(themeStyle = style) {
                val space = AndroidSpace(membership, hidden)
                key(hidden) {
                    LauncherApp(
                        platforms = listOf(PlatformConfig("PSP", PlatformKind.PSP)),
                        games = if (hidden) emptyList() else listOf(rom), favorites = favorites,
                        recentIds = listOf("app:qa.secret", "app:qa.public", rom.id),
                        installedApps = space.libraryApps(apps), availableApps = space.availableApps(apps),
                        itemOverrides = emptyMap(), androidGames = space.taggedKeys(setOf("app:qa.public")),
                        landscapeMode = LandscapeMode.AUTO, launcherLayoutMode = layout, themeMode = ThemeMode.SYSTEM,
                        useDynamicColor = false, themeColor = ThemeColor.PINK, safeMargins = SafeMarginSettings(),
                        scraperSettings = ScraperSettings(), tabOrder = emptyList(), itemOrders = emptyMap(),
                        languageMode = "system", isScanning = false, showHomePrompt = false,
                        onPickFolder = {}, onSelectEmulator = { _, _ -> }, onSaveLaunchConfig = { _, _ -> },
                        onClearEmulator = {}, onUseInternalEmulator = {}, onScanPlatform = {}, onRescanAll = {},
                        onLaunchGame = { launched = it.id }, onToggleFavorite = {},
                        onToggleAndroidFavorite = {
                            val key = "app:${it.packageName}"
                            favorites = if (key in favorites) favorites - key else favorites + key
                        },
                        onToggleAndroidGame = {
                            val key = "app:${it.packageName}"
                            if (hidden) membership = if (key in membership) membership - key else membership + key
                        },
                        onAddAndroidGames = { added -> membership = membership + added.map { "app:${it.packageName}" } },
                        onDetectAndroidGames = { space.availableApps(apps) }, onSaveMetadata = { _, _ -> },
                        batchState = BatchScrapeState(), onStartBatch = {}, onCancelBatch = {},
                        onSaveItemOverride = { _, _, _, _ -> }, onLaunchAndroidApp = { launched = it.packageName },
                        onRefreshInstalledApps = {}, onOpenHomeSettings = {}, onSetLandscapeMode = {},
                        onSetLauncherLayoutMode = { layout = it }, onSetThemeMode = {}, onSetDynamicColor = {},
                        onSetThemeColor = {}, onSetSafeMargins = {}, onSaveScraperSettings = {}, onSaveTabOrder = {},
                        onSaveItemOrder = { _, order -> savedOrder = order }, onSetLanguageMode = {}, isDefaultHome = true,
                        onExitApp = {}, onDismissHomePrompt = {}, hiddenSpace = hidden,
                        onRegisterPreviousAction = { previousAction = it },
                        onReturnToMain = { sequence.reset(); hidden = false },
                        onPreviousActivation = {
                            val switched = sequence.press(SystemClock.elapsedRealtime())
                            if (switched) hidden = !hidden
                            switched
                        }
                    )
                }
            }
        }
    }

    @Test fun logoSwitchFiltersFavoritesRecentAndManagementAndMovesAppsBack() {
        show()
        compose.onNodeWithText("Secret Game").assertDoesNotExist()
        compose.onNodeWithText("Public Game").assertExists()
        switchByLogo()
        compose.runOnIdle { assertTrue(hidden) }
        compose.onNodeWithContentDescription(t("space.hidden.manage")).assertIsDisplayed()
        compose.onNodeWithText("Secret Game").assertExists()
        compose.onNodeWithText("Shared ROM").assertDoesNotExist()
        compose.onNodeWithText("Public Game").assertDoesNotExist()
        compose.onNodeWithText("R1").performClick()
        compose.onNodeWithText("Secret Game").assertExists()
        compose.onNodeWithText("Public Game").assertDoesNotExist()
        compose.onNodeWithText("Shared ROM").assertDoesNotExist()
        compose.onNodeWithContentDescription(t("space.hidden.manage")).performClick()
        compose.onNodeWithText("Public Game").assertExists()
        // Move Public into hidden using its existing B add/remove action.
        compose.onNodeWithText("Public Game").performClick()
        compose.onNodeWithText("B").performClick()
        compose.runOnIdle { assertTrue("app:qa.public" in membership) }
        switchByLogo()
        compose.runOnIdle { assertFalse(hidden) }
        compose.onNodeWithText("Public Game").assertDoesNotExist()
        compose.onNodeWithText("Secret Game").assertDoesNotExist()
        compose.onNodeWithText("Shared ROM").assertExists()
        compose.onNodeWithText(t("launcher.bottom.settings")).performClick()
        compose.onNodeWithText(t("settings.platform.android.title")).performClick()
        compose.onNodeWithText("Public Game").assertDoesNotExist()
        compose.onNodeWithText("Secret Game").assertDoesNotExist()
        switchByLogo()
        compose.onNodeWithContentDescription(t("space.hidden.manage")).performClick()
        compose.onNodeWithText("Public Game").performClick()
        compose.onNodeWithText("B").performClick()
        switchByLogo()
        compose.onNodeWithText("Public Game").assertExists()
        compose.onNodeWithText("Secret Game").assertDoesNotExist()
    }

    @Test fun controllerAndLogoStayInactiveInHiddenUntilReturnIsClicked() {
        show()
        compose.onNodeWithText(t("launcher.bottom.settings")).performClick()
        repeat(5) { compose.runOnIdle { requireNotNull(previousAction).invoke() } }
        compose.runOnIdle { assertTrue(hidden) }
        repeat(5) { compose.runOnIdle { requireNotNull(previousAction).invoke() } }
        compose.runOnIdle { assertTrue(hidden) }
        repeat(5) { compose.onNodeWithTag("launcher.logo").performClick() }
        compose.runOnIdle { assertTrue(hidden) }
        compose.onNodeWithText(t("space.hidden.label")).assertDoesNotExist()
        compose.onAllNodes(hasContentDescription(t("launcher.center.favorites")) and
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).assertCountEquals(0)
        compose.onNodeWithText(BeaconTab.RECENT.localizedLabel(compose.activity)).assertDoesNotExist()
        compose.onNodeWithContentDescription(t("space.hidden.exit")).assertIsDisplayed().performClick()
        compose.runOnIdle { assertFalse(hidden) }
    }

    @Test fun emptyHiddenSpaceHasIconOnlyHeaderAndManualAddAndKeepsSettingsLayout() {
        membership = emptySet()
        hidden = true
        show()
        compose.onNodeWithText(t("space.hidden.empty.title")).assertIsDisplayed()
        compose.onNodeWithText(t("common.back")).assertDoesNotExist()
        val logoBounds = compose.onNodeWithTag("launcher.logo").fetchSemanticsNode().boundsInRoot
        val backBounds = compose.onNodeWithContentDescription(t("space.hidden.exit")).fetchSemanticsNode().boundsInRoot
        val addBounds = compose.onNodeWithContentDescription(t("space.hidden.manage")).fetchSemanticsNode().boundsInRoot
        val statusBounds = compose.onNodeWithTag("launcher.status").fetchSemanticsNode().boundsInRoot
        assertTrue(logoBounds.right <= backBounds.left)
        assertTrue(backBounds.right <= addBounds.left)
        assertTrue(addBounds.right < statusBounds.left)
        assertEquals(backBounds.width, addBounds.width, 1f)
        assertEquals(logoBounds.height, addBounds.height, 1f)
        compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
            java.io.File(compose.activity.externalCacheDir, "qa-hidden-empty-$style-${bitmap.width}.png")
                .outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        compose.onNodeWithContentDescription(t("space.hidden.manage")).performClick()
        compose.onNodeWithContentDescription(t("android.detect.action")).assertDoesNotExist()
        compose.onNodeWithText("Public Game").performClick()
        compose.onNodeWithText("B").performClick()
        compose.onNodeWithText("Secret Game").performClick()
        compose.onNodeWithText("B").performClick()
        compose.runOnIdle { assertEquals(setOf("app:qa.public", "app:qa.secret"), membership) }
        compose.onNodeWithText(t("launcher.bottom.settings")).performClick()
        compose.onNodeWithText(t("settings.platform.android.title")).assertIsDisplayed()
        compose.runOnIdle { layout = LauncherLayoutMode.GRID }
        switchByLogo()
        compose.runOnIdle { assertEquals(LauncherLayoutMode.GRID, layout) }
    }

    @Test fun hiddenAppsKeepLaunchAndReorderWithoutFavorites() {
        hidden = true
        membership = setOf("app:qa.public", "app:qa.secret")
        show()
        compose.onNodeWithText("A").performClick()
        compose.runOnIdle { assertEquals("qa.public", launched) }
        compose.onNodeWithText("B").assertDoesNotExist()
        compose.onAllNodesWithContentDescription(t("launcher.bottom.favorite")).assertCountEquals(0)
        compose.runOnIdle { assertTrue("app:qa.public" in favorites) }
        compose.onNodeWithText("R1").performClick()
        compose.onNodeWithText("B").assertDoesNotExist()
        compose.onAllNodesWithContentDescription(t("launcher.bottom.favorite")).assertCountEquals(0)
        compose.onNodeWithContentDescription(t("space.hidden.exit")).assertIsDisplayed()
        compose.onNodeWithText("R1").performClick()
        compose.onNodeWithText("R3").performClick()
        compose.runOnIdle { assertEquals(listOf("app:qa.secret", "app:qa.public"), savedOrder) }
        compose.runOnIdle { layout = LauncherLayoutMode.GRID }
        compose.onAllNodesWithContentDescription(t("launcher.bottom.favorite")).assertCountEquals(0)
        compose.onNodeWithText("R1").performClick()
        compose.onAllNodesWithContentDescription(t("launcher.bottom.favorite")).assertCountEquals(0)
    }

    @Test fun hiddenGamesButtonReturnsFromSettingsManagementAndEditor() {
        hidden = true
        show()
        compose.onNodeWithText(t("launcher.bottom.settings")).performClick()
        compose.onNodeWithContentDescription(t("space.hidden.exit")).assertDoesNotExist()
        compose.onNodeWithContentDescription(t("space.hidden.games")).performClick()
        compose.onNodeWithText("Secret Game").assertIsDisplayed()
        compose.runOnIdle { assertTrue(hidden) }
        compose.onNodeWithContentDescription(t("space.hidden.manage")).performClick()
        compose.onNodeWithContentDescription(t("space.hidden.games")).performClick()
        compose.onNodeWithText("Public Game").assertDoesNotExist()
        compose.onNodeWithText("Secret Game").assertIsDisplayed()
        compose.onNodeWithText("Secret Game").performTouchInput { longClick() }
        compose.onNodeWithContentDescription(t("space.hidden.games")).performClick()
        compose.onNodeWithText("Secret Game").assertIsDisplayed()
        compose.runOnIdle { assertTrue(hidden) }
        compose.onNodeWithContentDescription(t("space.hidden.exit")).performClick()
        compose.runOnIdle { assertFalse(hidden) }
    }

    companion object {
        @JvmStatic @Parameterized.Parameters(name = "{0}")
        fun styles() = ThemeStyle.entries.map { arrayOf(it) }
    }
}
