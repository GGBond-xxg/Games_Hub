package com.bond.md3elauncher.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.md3elauncher.data.ThemeMode
import com.bond.md3elauncher.data.ThemeStyle
import com.bond.md3elauncher.i18n.I18n
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Before
import org.junit.Test

/** Isolated header verification; does not open MainActivity or write launcher data. */
class BrandNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun landscape() {
        compose.runOnUiThread {
            compose.activity.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        compose.waitForIdle()
    }

    @Test fun brandReplacesL1AndFavoritesKeepsItsOwnTabAtPhoneAndTabletWidths() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val favorites = I18n.t(context, "launcher.center.favorites", "收藏")
        val previousCategory = I18n.t(context, "launcher.navigation.previous_tab", "上一个分类（L1）")
        val recent = BeaconTab.RECENT.localizedLabel(context)
        val tabs = listOf(BeaconTab.NOW, BeaconTab.RECENT, BeaconTab.GBA, BeaconTab.NES, BeaconTab.ANDROID)
        var current by mutableStateOf(BeaconTab.RECENT)
        var mode by mutableStateOf(ThemeMode.LIGHT)
        var style by mutableStateOf(ThemeStyle.entries.first())
        var widthDp by mutableStateOf(640)
        var previous = 0
        var next = 0
        compose.setContent {
            val density = compose.activity.resources.displayMetrics.widthPixels.toFloat() / widthDp
            val configuration = android.content.res.Configuration(LocalConfiguration.current).apply {
                uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (mode == ThemeMode.DARK) android.content.res.Configuration.UI_MODE_NIGHT_YES
                    else android.content.res.Configuration.UI_MODE_NIGHT_NO
            }
            CompositionLocalProvider(LocalDensity provides Density(density), LocalConfiguration provides configuration) {
                GameHubTheme(themeStyle = style, themeMode = mode, useDynamicColor = false) {
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                        StyleBackdrop {
                            Box(Modifier.testTag("header")) {
                                BeaconTopBar(tabs, current, { current = it }, { previous++ }, { next++ })
                            }
                        }
                    }
                }
            }
        }
        val cases = ThemeStyle.entries.flatMap { themeStyle ->
            listOf(640, 1100).flatMap { width ->
                listOf(ThemeMode.LIGHT, ThemeMode.DARK).map { Triple(themeStyle, width, it) }
            }
        }
        for ((themeStyle, width, theme) in cases) {
            compose.runOnIdle { style = themeStyle; widthDp = width; mode = theme }
            compose.onNodeWithText("L1").assertDoesNotExist()
            compose.onNodeWithContentDescription(favorites).assertIsDisplayed().performClick().assertIsSelected()
            compose.runOnIdle { assertEquals(BeaconTab.NOW, current) }
            compose.onNodeWithText(recent).performClick()
            compose.onNodeWithContentDescription(favorites).assertIsNotSelected()
            compose.runOnIdle { assertEquals(BeaconTab.RECENT, current) }
            compose.onNodeWithContentDescription(previousCategory).assertIsDisplayed().performClick()
            compose.runOnIdle { assertEquals(BeaconTab.RECENT, current) }
            compose.onNodeWithText("R1").performClick()
            val logoBounds = compose.onNodeWithContentDescription(previousCategory).fetchSemanticsNode().boundsInRoot
            val favoritesBounds = compose.onNodeWithContentDescription(favorites).fetchSemanticsNode().boundsInRoot
            val headerBounds = compose.onNodeWithTag("header").fetchSemanticsNode().boundsInRoot
            assertTrue(logoBounds.left >= headerBounds.left && logoBounds.right <= headerBounds.right)
            assertTrue(logoBounds.right <= favoritesBounds.left)
            compose.onNodeWithContentDescription(favorites).performClick()
            val bitmap = compose.onNodeWithTag("header").captureToImage().asAndroidBitmap()
            try {
                context.openFileOutput("brand-${style.name}-$widthDp-${theme.name}.png", 0).use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            } finally { bitmap.recycle() }
        }
        val expected = ThemeStyle.entries.size * 4
        compose.runOnIdle { assertEquals(expected, previous); assertEquals(expected, next) }
    }
}
