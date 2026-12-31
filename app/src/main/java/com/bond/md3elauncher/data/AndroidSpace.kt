package com.bond.md3elauncher.data

/** Visibility is separate from Android game tags so moving back preserves prior main-space tags. */
data class AndroidSpace(val hiddenKeys: Set<String>, val hidden: Boolean) {
    fun libraryApps(apps: List<InstalledApp>): List<InstalledApp> = apps.filter {
        ("app:${it.packageName}" in hiddenKeys) == hidden
    }

    fun availableApps(apps: List<InstalledApp>): List<InstalledApp> =
        if (hidden) apps else libraryApps(apps)

    fun taggedKeys(mainKeys: Set<String>): Set<String> =
        if (hidden) hiddenKeys else mainKeys - hiddenKeys
}
