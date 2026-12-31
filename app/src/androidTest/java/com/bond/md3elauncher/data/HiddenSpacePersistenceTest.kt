package com.bond.md3elauncher.data

import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import com.bond.md3elauncher.io.LauncherBackup
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID

/** All files and preferences are isolated from the device's actual launcher library. */
class HiddenSpacePersistenceTest {
    @Test fun membershipSurvivesRecreationAndBackupWithoutChangingMainTagsOrSettings() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val prefix = "qa-hidden-${UUID.randomUUID()}"
        val directory = File(target.cacheDir, prefix).apply { mkdirs() }
        val names = mutableSetOf<String>()
        val isolated = object : ContextWrapper(target) {
            override fun getSharedPreferences(name: String, mode: Int) =
                target.getSharedPreferences("$prefix-$name".also { names.add(it) }, mode)
            override fun getFilesDir() = File(directory, "files").apply { mkdirs() }
            override fun getCacheDir() = File(directory, "cache").apply { mkdirs() }
        }
        try {
            val store = LauncherStore(isolated)
            assertTrue(store.loadHiddenAndroidGames().isEmpty())
            store.setAndroidGame("app:qa.game", true)
            store.setFavorite("app:qa.game", true)
            store.pushRecent("app:qa.game")
            store.saveLauncherLayoutMode(LauncherLayoutMode.GRID)
            store.setHiddenAndroidGame("app:qa.game", true)
            store.addHiddenAndroidGames(setOf("app:qa.other", "rom:must-not-hide"))
            val recreated = LauncherStore(isolated)
            assertEquals(setOf("app:qa.game", "app:qa.other"), recreated.loadHiddenAndroidGames())
            assertEquals(setOf("app:qa.game"), recreated.loadAndroidGames())
            val backup = LauncherBackup(isolated)
            val uri = Uri.fromFile(File(directory, "backup.zip"))
            backup.export(uri)
            store.setHiddenAndroidGame("app:qa.game", false)
            store.setHiddenAndroidGame("app:qa.other", false)
            assertEquals(setOf("app:qa.game"), store.loadAndroidGames())
            backup.restore(uri)
            assertEquals(setOf("app:qa.game", "app:qa.other"), store.loadHiddenAndroidGames())
            assertEquals(setOf("app:qa.game"), store.loadFavorites())
            assertEquals(listOf("app:qa.game"), store.loadRecent())
            assertEquals(LauncherLayoutMode.GRID, store.loadLauncherLayoutMode())
        } finally {
            names.forEach { target.deleteSharedPreferences(it) }
            directory.deleteRecursively()
        }
    }
}
