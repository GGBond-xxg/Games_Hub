package com.bond.md3elauncher.ui

import android.content.pm.ActivityInfo
import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.graphics.asAndroidBitmap
import com.bond.md3elauncher.data.InstalledApp
import com.bond.md3elauncher.data.ThemeStyle
import com.bond.md3elauncher.i18n.I18n
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/** Uses isolated compositions and callbacks; does not change the device's library. */
@RunWith(Parameterized::class)
class AndroidGameDetectionTest(private val style: ThemeStyle) {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private fun t(key: String) = I18n.t(compose.activity, key, key)
    private val games = listOf(
        InstalledApp("Game One", "qa.one", true),
        InstalledApp("Game Two", "qa.two", true),
        InstalledApp("Already added", "qa.old", true),
        InstalledApp("Ordinary app", "qa.app")
    )
    private fun show(scan: suspend () -> List<InstalledApp> = { games }, add: (List<InstalledApp>) -> Unit) {
        compose.runOnUiThread { compose.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.setContent {
            GameHubTheme(themeStyle = style) {
                Surface {
                    BeaconTopBar(listOf(BeaconTab.NOW, BeaconTab.ANDROID), BeaconTab.ANDROID, {}, {}, {},
                        beforeStatus = { AndroidGameDetectionAction(setOf("app:qa.old"), scan, add) })
                }
            }
        }
        compose.onNodeWithContentDescription(t("android.detect.action")).performClick()
        compose.waitForIdle()
    }

    @Test fun selectionOnlyAddsConfirmedNewGames() {
        var added = emptyList<InstalledApp>()
        show { added = it }
        compose.onNodeWithText("Already added").assertDoesNotExist()
        compose.onNodeWithText("Ordinary app").assertDoesNotExist()
        compose.onNodeWithText("Game One").assertIsDisplayed()
        compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
            java.io.File(compose.activity.externalCacheDir, "qa-android-detection-$style-${bitmap.width}.png")
                .outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1)
        compose.onNodeWithText("Game Two").performClick()
        compose.onNodeWithText(t("android.detect.add")).performClick()
        compose.runOnIdle { assertEquals(listOf("qa.one"), added.map { it.packageName }) }
    }

    @Test fun deselectAllSelectAllAndCancelDoNotWrite() {
        var writes = 0
        show { writes++ }
        compose.onNodeWithText(t("android.detect.none")).performClick()
        compose.onNodeWithText(t("android.detect.add")).assertIsNotEnabled()
        compose.onNodeWithText(t("android.detect.all")).performClick()
        compose.onNodeWithText(t("android.detect.add")).assertIsEnabled()
        compose.onNodeWithText(t("common.cancel")).performClick()
        compose.runOnIdle { assertEquals(0, writes) }
    }

    @Test fun emptyScanCanBeDismissed() {
        show(scan = { emptyList() }) { fail("Empty scan must not add anything") }
        compose.onNodeWithText(t("android.detect.empty")).assertIsDisplayed()
        compose.onNodeWithText(t("common.done")).performClick()
    }

    @Test fun failedScanCanBeRetried() {
        show(scan = { error("test failure") }) { fail("Failed scan must not add anything") }
        compose.onNodeWithText(t("android.detect.failed")).assertIsDisplayed()
        compose.onNodeWithText(t("common.done")).performClick()
        compose.onNodeWithContentDescription(t("android.detect.action")).assertIsEnabled()
    }

    @Test fun longListScrollsWhileConfirmationStaysReachable() {
        var added = emptyList<InstalledApp>()
        show(scan = { (1..30).map { InstalledApp("Game $it", "qa.game$it", true) } }) { added = it }
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(29)
        compose.onNodeWithText("Game 30").assertIsDisplayed().performClick()
        compose.onNodeWithText(t("android.detect.add")).assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(29, added.size); assertFalse(added.any { it.packageName == "qa.game30" }) }
    }

    @Test fun headerActionSitsToTheLeftOfStatusAndKeepsNavigation() {
        show { }
        compose.onNodeWithText(t("common.cancel")).performClick()
        compose.onNodeWithText(t("android.detect.action")).assertDoesNotExist()
        compose.onNodeWithText(t("android.detect.scanning")).assertDoesNotExist()
        val action = compose.onNodeWithContentDescription(t("android.detect.action")).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        val status = compose.onNodeWithTag("launcher.status").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(action.right <= status.left)
        assertTrue(action.top < status.bottom && action.bottom > status.top)
        compose.onNodeWithText("R1").assertIsDisplayed()
        compose.onNodeWithContentDescription(t("launcher.navigation.previous_tab")).assertIsDisplayed()
    }

    companion object {
        @JvmStatic @Parameterized.Parameters(name = "{0}")
        fun styles() = ThemeStyle.entries.map { arrayOf(it) }
    }
}
