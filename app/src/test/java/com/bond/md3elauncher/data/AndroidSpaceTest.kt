package com.bond.md3elauncher.data

import org.junit.Assert.*
import org.junit.Test

class AndroidSpaceTest {
    private val apps = listOf(InstalledApp("Public", "qa.public"), InstalledApp("Private", "qa.private"))
    private val hiddenKeys = setOf("app:qa.private")

    @Test fun mainSpaceOmitsHiddenAppsFromLibraryManagementAndDetectionSources() {
        val main = AndroidSpace(hiddenKeys, false)
        assertEquals(listOf(apps.first()), main.libraryApps(apps))
        assertEquals(listOf(apps.first()), main.availableApps(apps))
        assertEquals(setOf("app:qa.public"), main.taggedKeys(setOf("app:qa.public", "app:qa.private")))
    }

    @Test fun hiddenLibraryContainsMembersWhileManagementOffersAllInstalledApps() {
        val hidden = AndroidSpace(hiddenKeys, true)
        assertEquals(listOf(apps.last()), hidden.libraryApps(apps))
        assertEquals(apps, hidden.availableApps(apps))
        assertEquals(hiddenKeys, hidden.taggedKeys(setOf("app:qa.public")))
    }

    @Test fun removingMembershipRestoresOriginalMainVisibilityAndGameTags() {
        val main = AndroidSpace(emptySet(), false)
        assertEquals(apps, main.libraryApps(apps))
        assertEquals(hiddenKeys, main.taggedKeys(hiddenKeys))
        assertTrue(AndroidSpace(emptySet(), true).libraryApps(apps).isEmpty())
    }
}
