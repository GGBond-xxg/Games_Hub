package com.bond.md3elauncher.data

import android.content.Context
import androidx.core.content.edit
import com.bond.md3elauncher.system.CustomLaunchConfig
import org.json.JSONArray
import org.json.JSONObject

class LauncherStore(context: Context) {
    private val prefs = context.getSharedPreferences("md3e_launcher_store", Context.MODE_PRIVATE)

    fun loadPlatforms(): List<PlatformConfig> {
        val raw = prefs.getString(KEY_PLATFORMS, null) ?: return defaultPlatforms()
        val loaded = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val kind = PlatformKind.valueOf(obj.getString("kind"))
                    add(
                        PlatformConfig(
                            id = obj.getString("id"),
                            kind = kind,
                            folderUri = obj.optStringOrNull("folderUri"),
                            emulatorPackage = obj.optStringOrNull("emulatorPackage"),
                            emulatorName = obj.optStringOrNull("emulatorName"),
                            gameCount = obj.optInt("gameCount", 0),
                            lastScanAt = obj.optLong("lastScanAt", 0L),
                            launchConfig = CustomLaunchConfig.decode(obj.optJSONObject("launchConfig"))
                        )
                    )
                }
            }
        }.getOrElse { defaultPlatforms() }
        return mergeDefaultPlatforms(loaded)
    }

    fun savePlatforms(platforms: List<PlatformConfig>) {
        val arr = JSONArray()
        platforms.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("kind", p.kind.name)
                    .putNullable("folderUri", p.folderUri)
                    .putNullable("emulatorPackage", p.emulatorPackage)
                    .putNullable("emulatorName", p.emulatorName)
                    .put("gameCount", p.gameCount)
                    .put("lastScanAt", p.lastScanAt)
                    .put("launchConfig", CustomLaunchConfig.encode(p.launchConfig))
            )
        }
        prefs.edit { putString(KEY_PLATFORMS, arr.toString()) }
    }

    var recoveredLibrary: Boolean = false
        private set

    fun loadGames(): List<GameItem> {
        val result = GameLibraryCodec.recover(prefs.getString(KEY_GAMES, null), prefs.getString(KEY_GAMES_BACKUP, null))
        recoveredLibrary = result.rejected > 0
        return result.games
    }

    fun saveGames(games: List<GameItem>) {
        val next = GameLibraryCodec.encode(games)
        prefs.edit {
            val previous = prefs.getString(KEY_GAMES, null)
            if (previous != null && GameLibraryCodec.decode(previous)?.rejected == 0 && previous != next) {
                putString(KEY_GAMES_BACKUP, previous)
            }
            putString(KEY_GAMES, next)
        }
    }

    fun loadFavorites(): Set<String> = prefs.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    fun setFavorite(key: String, favorite: Boolean) {
        val next = loadFavorites().toMutableSet()
        if (favorite) next.add(key) else next.remove(key)
        prefs.edit { putStringSet(KEY_FAVORITES, next) }
    }

    fun loadAndroidGames(): Set<String> = prefs.getStringSet(KEY_ANDROID_GAMES, emptySet()) ?: emptySet()

    fun setAndroidGame(key: String, enabled: Boolean) {
        val next = loadAndroidGames().toMutableSet()
        if (enabled) next.add(key) else next.remove(key)
        prefs.edit { putStringSet(KEY_ANDROID_GAMES, next) }
    }

    fun addAndroidGames(keys: Set<String>) {
        prefs.edit { putStringSet(KEY_ANDROID_GAMES, loadAndroidGames() + keys) }
    }

    fun loadHiddenAndroidGames(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN_ANDROID_GAMES, emptySet()).orEmpty().toSet()

    fun setHiddenAndroidGame(key: String, enabled: Boolean) {
        if (!key.startsWith("app:") || key.length <= 4) return
        val next = loadHiddenAndroidGames().toMutableSet()
        if (enabled) next.add(key) else next.remove(key)
        prefs.edit { putStringSet(KEY_HIDDEN_ANDROID_GAMES, next) }
    }

    fun addHiddenAndroidGames(keys: Set<String>) {
        val next = loadHiddenAndroidGames() + keys.filter { it.startsWith("app:") && it.length > 4 }
        prefs.edit { putStringSet(KEY_HIDDEN_ANDROID_GAMES, next) }
    }

    fun loadRecent(): List<String> {
        val raw = prefs.getString(KEY_RECENT, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrElse { emptyList() }
    }

    fun pushRecent(gameId: String) {
        val next = loadRecent().toMutableList()
        next.remove(gameId)
        next.add(0, gameId)
        val arr = JSONArray()
        next.take(20).forEach { arr.put(it) }
        prefs.edit { putString(KEY_RECENT, arr.toString()) }
        saveItemOrder("recent", emptyList())
    }

    fun loadItemOverrides(): Map<String, ItemOverride> {
        val raw = prefs.getString(KEY_ITEM_OVERRIDES, null) ?: return emptyMap()
        return runCatching {
            val arr = JSONArray(raw)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val key = obj.getString("key")
                    val legacyImagePath = obj.optStringOrNull("imagePath")
                    val hasSeparateImageFields = obj.has("previewImagePath") || obj.has("gridImagePath")
                    put(
                        key,
                        ItemOverride(
                            key = key,
                            title = obj.optStringOrNull("title"),
                            previewImagePath = if (hasSeparateImageFields) {
                                obj.optStringOrNull("previewImagePath")
                            } else {
                                legacyImagePath
                            },
                            gridImagePath = if (hasSeparateImageFields) {
                                obj.optStringOrNull("gridImagePath")
                            } else {
                                legacyImagePath
                            },
                            metadata = GameMetadata.fromJson(obj.optJSONObject("metadata"))
                        )
                    )
                }
            }
        }.getOrElse { emptyMap() }
    }

    fun saveItemOverride(override: ItemOverride) {
        val next = loadItemOverrides().toMutableMap()
        val title = override.title?.trim()?.takeIf { it.isNotBlank() }
        val previewImagePath = override.previewImagePath?.takeIf { it.isNotBlank() }
        val gridImagePath = override.gridImagePath?.takeIf { it.isNotBlank() }
        if (title == null && previewImagePath == null && gridImagePath == null && override.metadata.isEmpty) {
            next.remove(override.key)
        } else {
            next[override.key] = override.copy(
                title = title,
                previewImagePath = previewImagePath,
                gridImagePath = gridImagePath
            )
        }
        saveItemOverrides(next.values.toList())
    }

    private fun saveItemOverrides(overrides: List<ItemOverride>) {
        val arr = JSONArray()
        overrides.forEach { item ->
            arr.put(
                JSONObject()
                    .put("key", item.key)
                    .putNullable("title", item.title)
                    .putNullable("previewImagePath", item.previewImagePath)
                    .putNullable("gridImagePath", item.gridImagePath)
                    .put("metadata", item.metadata.cleaned().toJson())
                    // Keep a legacy value so older builds can still display at least one custom image.
                    .putNullable("imagePath", item.gridImagePath ?: item.previewImagePath)
            )
        }
        prefs.edit { putString(KEY_ITEM_OVERRIDES, arr.toString()) }
    }

    fun shouldShowHomePrompt(): Boolean = !prefs.getBoolean(KEY_HOME_PROMPT_DONE, false)

    fun markHomePromptDone() {
        prefs.edit { putBoolean(KEY_HOME_PROMPT_DONE, true) }
    }

    fun loadLandscapeMode(): LandscapeMode {
        val raw = prefs.getString(KEY_LANDSCAPE_MODE, LandscapeMode.AUTO.name) ?: LandscapeMode.AUTO.name
        return runCatching { LandscapeMode.valueOf(raw) }.getOrDefault(LandscapeMode.AUTO)
    }

    fun saveLandscapeMode(mode: LandscapeMode) {
        prefs.edit { putString(KEY_LANDSCAPE_MODE, mode.name) }
    }

    fun loadLauncherLayoutMode(defaultMode: LauncherLayoutMode = LauncherLayoutMode.LIST): LauncherLayoutMode {
        val raw = prefs.getString(KEY_LAUNCHER_LAYOUT_MODE, null) ?: return defaultMode
        return runCatching { LauncherLayoutMode.valueOf(raw) }.getOrDefault(defaultMode)
    }

    fun saveLauncherLayoutMode(mode: LauncherLayoutMode) {
        prefs.edit { putString(KEY_LAUNCHER_LAYOUT_MODE, mode.name) }
    }

    fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        return runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    fun loadThemeStyle(): ThemeStyle = runCatching {
        ThemeStyle.valueOf(prefs.getString("theme_style", "M3") ?: "M3")
    }.getOrDefault(ThemeStyle.M3)
    fun saveThemeStyle(style: ThemeStyle) { prefs.edit { putString("theme_style", style.name) } }
    fun loadBackgroundMotion() = prefs.getBoolean("background_motion", false)
    fun saveBackgroundMotion(enabled: Boolean) { prefs.edit { putBoolean("background_motion", enabled) } }
    fun loadGlassSettings() = GlassSettings.decode(prefs.getString("glass_settings", null))
    fun saveGlassSettings(settings: GlassSettings) { prefs.edit { putString("glass_settings", settings.clamped().toJson()) } }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.name) }
    }

    fun loadUseDynamicColor(): Boolean = prefs.getBoolean(KEY_DYNAMIC_COLOR, true)

    fun saveUseDynamicColor(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    fun loadThemeColor(): ThemeColor {
        val raw = prefs.getString(KEY_THEME_COLOR, ThemeColor.PINK.name) ?: ThemeColor.PINK.name
        return runCatching { ThemeColor.valueOf(raw) }.getOrDefault(ThemeColor.PINK)
    }

    fun saveThemeColor(color: ThemeColor) {
        prefs.edit { putString(KEY_THEME_COLOR, color.name) }
    }

    fun loadSafeMargins(): SafeMarginSettings = SafeMarginSettings(
        leftDp = prefs.getInt(KEY_SAFE_MARGIN_LEFT, SafeMarginSettings.DEFAULT_DP),
        rightDp = prefs.getInt(KEY_SAFE_MARGIN_RIGHT, SafeMarginSettings.DEFAULT_DP)
    ).clamped()

    fun saveSafeMargins(settings: SafeMarginSettings) {
        val clean = settings.clamped()
        prefs.edit {
            putInt(KEY_SAFE_MARGIN_LEFT, clean.leftDp)
            putInt(KEY_SAFE_MARGIN_RIGHT, clean.rightDp)
        }
    }

    fun resetSafeMargins() {
        saveSafeMargins(SafeMarginSettings())
    }

    fun loadTabOrder(): List<String> {
        val raw = prefs.getString(KEY_TAB_ORDER, null) ?: return defaultTabOrder()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrElse { defaultTabOrder() }
    }

    fun saveTabOrder(order: List<String>) {
        val allowed = setOf("NS", "PSP", "GBA", "GB", "SFC", "NES", "MD", "PS1", "N64", "ARCADE", "ANDROID")
        val clean = (order.filter { it in allowed } + defaultTabOrder()).distinct()
        val arr = JSONArray()
        clean.forEach { arr.put(it) }
        prefs.edit { putString(KEY_TAB_ORDER, arr.toString()) }
    }

    fun loadItemOrders(): Map<String, List<String>> {
        val raw = prefs.getString(KEY_ITEM_ORDERS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val scope = keys.next()
                    val arr = obj.optJSONArray(scope) ?: continue
                    val order = buildList {
                        for (i in 0 until arr.length()) {
                            val value = arr.optString(i).takeIf { it.isNotBlank() }
                            if (value != null) add(value)
                        }
                    }.distinct()
                    if (order.isNotEmpty()) put(scope, order)
                }
            }
        }.getOrElse { emptyMap() }
    }

    fun saveItemOrder(scope: String, order: List<String>) {
        val cleanScope = scope.trim().takeIf { it.isNotBlank() } ?: return
        val cleanOrder = order.mapNotNull { value -> value.trim().takeIf { it.isNotBlank() } }.distinct()
        val next = loadItemOrders().toMutableMap()
        if (cleanOrder.isEmpty()) {
            next.remove(cleanScope)
        } else {
            next[cleanScope] = cleanOrder
        }
        val obj = JSONObject()
        next.forEach { (key, values) ->
            val arr = JSONArray()
            values.forEach { arr.put(it) }
            obj.put(key, arr)
        }
        prefs.edit { putString(KEY_ITEM_ORDERS, obj.toString()) }
    }


    fun loadLanguageMode(): String {
        val raw = prefs.getString(KEY_LANGUAGE_MODE, "system") ?: "system"
        return raw.takeIf { it in setOf("system", "en", "zh", "zh-Hant") } ?: "system"
    }

    fun saveLanguageMode(mode: String) {
        val clean = mode.takeIf { it in setOf("system", "en", "zh", "zh-Hant") } ?: "system"
        prefs.edit { putString(KEY_LANGUAGE_MODE, clean) }
    }

    fun loadScraperSettings(): ScraperSettings = ScraperSettings(
        useLibretro = prefs.getBoolean(KEY_SCRAPER_LIBRETRO, true),
        theGamesDbApiKey = prefs.getString(KEY_SCRAPER_TGDB, "").orEmpty(),
        steamGridDbApiKey = prefs.getString(KEY_SCRAPER_STEAMGRID, "").orEmpty(),
        screenScraperUser = prefs.getString(KEY_SCRAPER_SCREEN_USER, "").orEmpty(),
        screenScraperPassword = prefs.getString(KEY_SCRAPER_SCREEN_PASS, "").orEmpty(),
        screenScraperDevId = prefs.getString("scraper_screenscraper_dev_id", "").orEmpty(),
        screenScraperDevPassword = prefs.getString("scraper_screenscraper_dev_pass", "").orEmpty()
    )

    fun saveScraperSettings(settings: ScraperSettings) {
        prefs.edit {
            putBoolean(KEY_SCRAPER_LIBRETRO, settings.useLibretro)
            putString(KEY_SCRAPER_TGDB, settings.theGamesDbApiKey.trim())
            putString(KEY_SCRAPER_STEAMGRID, settings.steamGridDbApiKey.trim())
            putString(KEY_SCRAPER_SCREEN_USER, settings.screenScraperUser.trim())
            putString(KEY_SCRAPER_SCREEN_PASS, settings.screenScraperPassword.trim())
            putString("scraper_screenscraper_dev_id", settings.screenScraperDevId.trim())
            putString("scraper_screenscraper_dev_pass", settings.screenScraperDevPassword.trim())
        }
    }

    private fun defaultPlatforms(): List<PlatformConfig> = listOf(
        PlatformConfig(id = PlatformKind.PSP.name, kind = PlatformKind.PSP),
        PlatformConfig(id = PlatformKind.SWITCH.name, kind = PlatformKind.SWITCH),
        PlatformConfig(id = PlatformKind.GBA.name, kind = PlatformKind.GBA),
        PlatformConfig(id = PlatformKind.GB.name, kind = PlatformKind.GB),
        PlatformConfig(id = PlatformKind.SFC.name, kind = PlatformKind.SFC),
        PlatformConfig(id = PlatformKind.NES.name, kind = PlatformKind.NES),
        PlatformConfig(id = PlatformKind.MD.name, kind = PlatformKind.MD),
        PlatformConfig(id = PlatformKind.PS1.name, kind = PlatformKind.PS1),
        PlatformConfig(id = PlatformKind.N64.name, kind = PlatformKind.N64),
        PlatformConfig(id = PlatformKind.ARCADE.name, kind = PlatformKind.ARCADE),
        PlatformConfig(id = PlatformKind.PS2.name, kind = PlatformKind.PS2),
        PlatformConfig(id = PlatformKind.NDS.name, kind = PlatformKind.NDS),
        PlatformConfig(id = PlatformKind.N3DS.name, kind = PlatformKind.N3DS),
        PlatformConfig(id = PlatformKind.GC.name, kind = PlatformKind.GC),
        PlatformConfig(id = PlatformKind.WII.name, kind = PlatformKind.WII),
        PlatformConfig(id = PlatformKind.DREAMCAST.name, kind = PlatformKind.DREAMCAST),
        PlatformConfig(id = PlatformKind.SMS.name, kind = PlatformKind.SMS),
        PlatformConfig(id = PlatformKind.GG.name, kind = PlatformKind.GG),
        PlatformConfig(id = PlatformKind.SG1000.name, kind = PlatformKind.SG1000)
    )

    private fun mergeDefaultPlatforms(platforms: List<PlatformConfig>): List<PlatformConfig> {
        val existingIds = platforms.map { it.id }.toSet()
        return platforms + defaultPlatforms().filter { it.id !in existingIds }
    }

    private fun defaultTabOrder(): List<String> = listOf("PSP", "NS", "GBA", "GB", "SFC", "NES", "MD", "PS1", "N64", "ARCADE", "ANDROID")

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

    private fun JSONObject.putNullable(key: String, value: String?): JSONObject {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
        return this
    }

    companion object {
        private const val KEY_PLATFORMS = "platforms"
        private const val KEY_GAMES = "games"
        private const val KEY_GAMES_BACKUP = "games_previous_valid"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_RECENT = "recent"
        private const val KEY_ITEM_OVERRIDES = "item_overrides"
        private const val KEY_HOME_PROMPT_DONE = "home_prompt_done"
        private const val KEY_ANDROID_GAMES = "android_games"
        private const val KEY_HIDDEN_ANDROID_GAMES = "hidden_android_games"
        private const val KEY_LANDSCAPE_MODE = "landscape_mode"
        private const val KEY_LAUNCHER_LAYOUT_MODE = "launcher_layout_mode"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_THEME_COLOR = "theme_color"
        private const val KEY_SAFE_MARGIN_LEFT = "safe_margin_left"
        private const val KEY_SAFE_MARGIN_RIGHT = "safe_margin_right"
        private const val KEY_TAB_ORDER = "tab_order"
        private const val KEY_ITEM_ORDERS = "item_orders"
        private const val KEY_SCRAPER_LIBRETRO = "scraper_libretro"
        private const val KEY_SCRAPER_TGDB = "scraper_tgdb_key"
        private const val KEY_SCRAPER_STEAMGRID = "scraper_steamgrid_key"
        private const val KEY_SCRAPER_SCREEN_USER = "scraper_screenscraper_user"
        private const val KEY_SCRAPER_SCREEN_PASS = "scraper_screenscraper_pass"
        private const val KEY_LANGUAGE_MODE = "language_mode"
    }
}
