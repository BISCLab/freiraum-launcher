package com.bisc.flauncher.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.bisc.flauncher.data.model.AppGridBarPosition
import com.bisc.flauncher.data.model.SearchScopes
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.BackgroundSource
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.ElementAppearance
import com.bisc.flauncher.data.model.SearchBarLook
import com.bisc.flauncher.data.model.SearchBars
import com.bisc.flauncher.data.model.ElementFillMode
import com.bisc.flauncher.data.model.ElementEffect
import com.bisc.flauncher.data.model.FillMode
import com.bisc.flauncher.data.model.GestureAction
import com.bisc.flauncher.data.model.GradientDirection
import com.bisc.flauncher.data.model.GestureActionType
import com.bisc.flauncher.data.model.HomeGesture
import com.bisc.flauncher.data.model.CategoryMode
import com.bisc.flauncher.data.model.SearchCategory
import com.bisc.flauncher.data.model.WebEngine
import com.bisc.flauncher.ui.theme.FontPreference
import com.bisc.flauncher.ui.theme.ThemePreference
import com.bisc.flauncher.ui.theme.defaultBoxFillColorFor
import com.bisc.flauncher.ui.theme.isDark
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/** Which edge a left/right-dependent layout favors - currently only the app overview's own
 *  alphabet rail and floating search button (see [SettingsRepository.appOverviewHandedness]). */
enum class Handedness { LEFT, RIGHT }

/** Shape every app icon is masked to - both the dock/search-button containers and the actual
 *  icon bitmaps rendered everywhere else (see [com.bisc.flauncher.util.AppIconLoader]). */
enum class IconShape { CIRCLE, ROUNDED_SQUARE, SQUARE, SQUIRCLE, TEARDROP, LEAF }

/** How every app icon is drawn besides its shape: how round a rounded square is (0-100 % of a
 *  circle's rounding), small icons filled into the shape, and a border around all of them. */
data class IconStyle(
    val cornerPercent: Int = 44,
    val fillSmall: Boolean = false,
    val border: Boolean = false,
    /** How wide the border shows, in dp, like the borders of all other parts. */
    val borderWidth: Float = 1f,
    val borderColor: Int = 0xCCFFFFFF.toInt(),
    /** 3D on every app icon, like the 3D of the other parts. */
    val effect: Boolean = false,
    val depth: Float = com.bisc.flauncher.data.model.DEFAULT_EFFECT_DEPTH,
    val depthStyle: com.bisc.flauncher.data.model.DepthStyle = com.bisc.flauncher.data.model.DepthStyle.RELIEF,
    /** One-color icons in own colors: the symbol and the surface behind it; null = system colors. */
    val monoSymbol: Int? = null,
    val monoSurface: Int? = null
)

/** The dots on app icons: the number of notifications in them, and their color; null = the accent. */
data class NotificationDotLook(val count: Boolean = false, val color: Int? = null)

/** Persistent settings in DataStore; each setting is exposed as a flow with its default value. */
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>
) {
    // ---- General ----

    val theme: Flow<ThemePreference> = dataStore.data.map { prefs ->
        prefs[THEME_KEY]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
            ?: ThemePreference.SYSTEM
    }

    val activeIconPack: Flow<String?> = dataStore.data.map { prefs -> prefs[ICON_PACK_KEY] }

    val fontPreference: Flow<FontPreference> = dataStore.data.map { prefs ->
        prefs[FONT_KEY]?.let { runCatching { FontPreference.valueOf(it) }.getOrNull() }
            ?: FontPreference.SYSTEM
    }

    val iconShape: Flow<IconShape> = dataStore.data.map { prefs ->
        prefs[ICON_SHAPE_KEY]?.let { runCatching { IconShape.valueOf(it) }.getOrNull() }
            ?: IconShape.ROUNDED_SQUARE
    }

    // 0..200, the icon's actual size as a percent of its normal size - 100 is neutral/default,
    // below shrinks, above grows; each app's own override screen can still adjust its own icon
    // individually on the same scale (see AppOverride.iconSizePercent).
    val iconSizePercent: Flow<Int> = dataStore.data.map { prefs -> prefs[ICON_SIZE_PERCENT_KEY] ?: 100 }

    // The general roundness: new rows and folders start with it, and parts without corners of their
    // own (search fields, rails) follow it. Set by designs and by the corners of the search bars.
    val defaultCornerRadiusPercent: Flow<Int> = dataStore.data.map { prefs -> prefs[DEFAULT_CORNER_RADIUS_PERCENT_KEY] ?: com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT }

    val folderCardAppearance: Flow<ElementAppearance> = lookOrBase("folder_card", ElementAppearance(borderEnabled = true))

    /** The search function screen's single, full-bleed appearance - covers both the backdrop and the
     *  results, which now float directly on it instead of sitting in a separate card (see the search
     *  redesign: the screen has no more layered boxes, just one themed fill behind everything). */
    val searchAppearance: Flow<ElementAppearance> = elementAppearanceFor("search_appearance", ElementAppearance())

    /** The global accent color (Design). The app list's scroll bubble and the charging animation
     *  follow it unless they have their own color set (null below = follow this one). */
    val accentColor: Flow<Int> = dataStore.data.map { prefs ->
        prefs[ACCENT_COLOR_KEY] ?: DEFAULT_ACCENT_COLOR
    }

    val chargingAnimationColor: Flow<Int?> = dataStore.data.map { it[CHARGING_ANIMATION_COLOR_KEY] }

    suspend fun setChargingAnimationColor(color: Int?) {
        dataStore.edit { if (color == null) it.remove(CHARGING_ANIMATION_COLOR_KEY) else it[CHARGING_ANIMATION_COLOR_KEY] = color }
    }

    val chargingAnimationEnabled: Flow<Boolean> = dataStore.data.map { it[CHARGING_ANIMATION_ENABLED_KEY] ?: true }


    // ---- search function ----

    val appListShowAzIndex: Flow<Boolean> = dataStore.data.map { it[SEARCH_SHOW_AZ_INDEX_KEY] ?: true }

    val searchHideStatusBar: Flow<Boolean> = dataStore.data.map { it[SEARCH_HIDE_STATUS_BAR_KEY] ?: true }

    /** Whether settings show their "?" tip buttons. Off by default. */
    val showSettingsTips: Flow<Boolean> = dataStore.data.map { it[SHOW_SETTINGS_TIPS_KEY] ?: true }

    /** Whether app icons show a dot while the app has a notification. */
    val showNotificationDots: Flow<Boolean> = dataStore.data.map { it[SHOW_NOTIFICATION_DOTS_KEY] ?: true }

    /** How the dots look: with the number of notifications in them, and in which color (null = accent). */
    val notificationDotLook: Flow<NotificationDotLook> = dataStore.data.map {
        NotificationDotLook(count = it[NOTIFICATION_DOT_COUNT_KEY] ?: false, color = it[NOTIFICATION_DOT_COLOR_KEY])
    }

    suspend fun setNotificationDotLook(look: NotificationDotLook) {
        dataStore.edit {
            it[NOTIFICATION_DOT_COUNT_KEY] = look.count
            look.color?.let { c -> it[NOTIFICATION_DOT_COLOR_KEY] = c } ?: it.remove(NOTIFICATION_DOT_COLOR_KEY)
        }
    }

    suspend fun setShowNotificationDots(show: Boolean) {
        dataStore.edit { it[SHOW_NOTIFICATION_DOTS_KEY] = show }
    }

    /** The accessibility mode: solid elements with strong borders, larger icons, no blur. */
    val accessibilityMode: Flow<Boolean> = dataStore.data.map { it[ACCESSIBILITY_MODE_KEY] ?: false }

    /** The settings open only after the device's own unlock. */
    val settingsLocked: Flow<Boolean> = dataStore.data.map { it[SETTINGS_LOCKED_KEY] ?: false }

    suspend fun setSettingsLocked(on: Boolean) {
        dataStore.edit { it[SETTINGS_LOCKED_KEY] = on }
    }

    suspend fun setAccessibilityMode(on: Boolean) {
        dataStore.edit { it[ACCESSIBILITY_MODE_KEY] = on }
    }

    suspend fun setShowSettingsTips(show: Boolean) {
        dataStore.edit { it[SHOW_SETTINGS_TIPS_KEY] = show }
    }

    /** How widgets with several pages are paged, and the look of their paging buttons. */
    val widgetPaging: Flow<com.bisc.flauncher.data.model.WidgetPaging> = dataStore.data.map { prefs ->
        com.bisc.flauncher.data.model.WidgetPaging(
            arrowStyle = prefs[WIDGET_ARROW_STYLE_KEY]?.let { runCatching { com.bisc.flauncher.data.model.WidgetArrowStyle.valueOf(it) }.getOrNull() }
                ?: com.bisc.flauncher.data.model.WidgetArrowStyle.CHEVRON,
            alphaPercent = prefs[WIDGET_ARROW_ALPHA_KEY] ?: 100,
            appearance = if (prefs[elementFillModeKeyEnum(WIDGET_ARROW_PREFIX)] == null) null
                else readElementAppearance(prefs, WIDGET_ARROW_PREFIX, ElementAppearance(), null),
            cornerRadiusPercent = prefs[WIDGET_ARROW_CORNER_KEY] ?: 40
        )
    }

    /** True once if paging buttons were switched on for all widgets before it became per widget. */
    suspend fun consumeLegacyPagingButtons(): Boolean {
        var buttons = false
        dataStore.edit { prefs ->
            buttons = prefs[WIDGET_PAGING_MODE_KEY] == "BUTTONS"
            prefs.remove(WIDGET_PAGING_MODE_KEY)
        }
        return buttons
    }

    suspend fun setWidgetPaging(paging: com.bisc.flauncher.data.model.WidgetPaging) {
        dataStore.edit { prefs ->
            prefs[WIDGET_ARROW_STYLE_KEY] = paging.arrowStyle.name
            prefs[WIDGET_ARROW_ALPHA_KEY] = paging.alphaPercent.coerceIn(0, 100)
            prefs[WIDGET_ARROW_CORNER_KEY] = paging.cornerRadiusPercent.coerceIn(0, 100)
        }
        val appearance = paging.appearance
        if (appearance != null) setElementAppearanceFor(WIDGET_ARROW_PREFIX, appearance) else resetElementAppearanceFor(WIDGET_ARROW_PREFIX)
    }

    /** How much the launcher animates (zoom, page depth, back gesture). */
    val motionLevel: Flow<com.bisc.flauncher.ui.MotionLevel> = dataStore.data.map { prefs ->
        prefs[MOTION_LEVEL_KEY]?.let { runCatching { com.bisc.flauncher.ui.MotionLevel.valueOf(it) }.getOrNull() }
            ?: com.bisc.flauncher.ui.MotionLevel.FULL
    }

    suspend fun setMotionLevel(level: com.bisc.flauncher.ui.MotionLevel) {
        dataStore.edit { it[MOTION_LEVEL_KEY] = level.name }
    }

    val motionPrefs: Flow<com.bisc.flauncher.ui.MotionPrefs> = dataStore.data.map { prefs ->
        com.bisc.flauncher.ui.MotionPrefs(
            appZoom = prefs[booleanPreferencesKey("motion_app_zoom")] ?: true,
            overlayZoom = prefs[booleanPreferencesKey("motion_overlay_zoom")] ?: true,
            folderZoom = prefs[booleanPreferencesKey("motion_folder_zoom")] ?: true,
            pageDepth = prefs[booleanPreferencesKey("motion_page_depth")] ?: true,
            backGesture = prefs[booleanPreferencesKey("motion_back_gesture")] ?: true,
            settingsSlide = prefs[booleanPreferencesKey("motion_settings_slide")] ?: true,
            logoShape = prefs[booleanPreferencesKey("motion_logo_shape")] ?: true,
            marquee = prefs[booleanPreferencesKey("motion_marquee")] ?: true,
            gestureRipples = prefs[booleanPreferencesKey("motion_gesture_ripples")] ?: true
        )
    }

    suspend fun setMotionPrefs(p: com.bisc.flauncher.ui.MotionPrefs) {
        dataStore.edit {
            it[booleanPreferencesKey("motion_app_zoom")] = p.appZoom
            it[booleanPreferencesKey("motion_overlay_zoom")] = p.overlayZoom
            it[booleanPreferencesKey("motion_folder_zoom")] = p.folderZoom
            it[booleanPreferencesKey("motion_page_depth")] = p.pageDepth
            it[booleanPreferencesKey("motion_back_gesture")] = p.backGesture
            it[booleanPreferencesKey("motion_settings_slide")] = p.settingsSlide
            it[booleanPreferencesKey("motion_logo_shape")] = p.logoShape
            it[booleanPreferencesKey("motion_marquee")] = p.marquee
            it[booleanPreferencesKey("motion_gesture_ripples")] = p.gestureRipples
        }
    }

    // ---- Designs ----

    /** The effects of the applied design; null = none. */
    val designEffects: Flow<com.bisc.flauncher.data.design.DesignEffects?> = dataStore.data.map { prefs ->
        prefs[DESIGN_EFFECTS_KEY]?.let { runCatching { com.bisc.flauncher.data.design.DesignJson.effects(org.json.JSONObject(it)) }.getOrNull() }
    }

    /** The applied design's page color: every page and the search show it instead of their own
     *  backgrounds, which stay stored as they are; null = each its own background. */
    val designPageColor: Flow<Int?> = dataStore.data.map { it[DESIGN_PAGE_COLOR_KEY] }

    suspend fun setDesignPageColor(color: Int?) {
        dataStore.edit { prefs -> color?.let { prefs[DESIGN_PAGE_COLOR_KEY] = it } ?: prefs.remove(DESIGN_PAGE_COLOR_KEY) }
    }

    suspend fun setDesignEffects(effects: com.bisc.flauncher.data.design.DesignEffects?) {
        dataStore.edit { prefs ->
            if (effects == null) prefs.remove(DESIGN_EFFECTS_KEY)
            else prefs[DESIGN_EFFECTS_KEY] = com.bisc.flauncher.data.design.DesignJson.effectsJson(effects).toString()
        }
    }

    /** The applied design's id; null = the user's own look. */
    val activeDesignId: Flow<String?> = dataStore.data.map { it[ACTIVE_DESIGN_KEY] }

    suspend fun setActiveDesignId(id: String?) {
        dataStore.edit { prefs -> if (id == null) prefs.remove(ACTIVE_DESIGN_KEY) else prefs[ACTIVE_DESIGN_KEY] = id }
    }

    /** What of the applied design was taken over (colors, shapes, effects by name); empty = all. */
    val activeDesignParts: Flow<Set<String>> = dataStore.data.map { it[ACTIVE_DESIGN_PARTS_KEY].orEmpty() }

    suspend fun setActiveDesignParts(parts: Set<String>) {
        dataStore.edit { prefs -> if (parts.isEmpty()) prefs.remove(ACTIVE_DESIGN_PARTS_KEY) else prefs[ACTIVE_DESIGN_PARTS_KEY] = parts }
    }

    /** An element's own look by its stored name, or null while it's automatic. */
    suspend fun elementAppearanceOrNull(prefix: String): ElementAppearance? {
        val prefs = dataStore.data.first()
        return if (prefs[elementFillModeKeyEnum(prefix)] == null) null else readElementAppearance(prefs, prefix, ElementAppearance(), null)
    }

    /** Sets an element's look by its stored name; null makes it automatic again. */
    suspend fun setElementAppearanceByName(prefix: String, appearance: ElementAppearance?) {
        if (appearance == null) resetElementAppearanceFor(prefix) else setElementAppearanceFor(prefix, appearance)
    }

    /** The wallpaper pack last applied; "" for plain backgrounds, null for none. */
    val activeWallpaperPackId: Flow<String?> = dataStore.data.map { it[ACTIVE_WALLPAPER_PACK_KEY] }

    suspend fun setActiveWallpaperPackId(id: String?) {
        dataStore.edit { if (id == null) it.remove(ACTIVE_WALLPAPER_PACK_KEY) else it[ACTIVE_WALLPAPER_PACK_KEY] = id }
    }

    /** Color mode of the settings and the welcome tour only. */
    val settingsThemeMode: Flow<com.bisc.flauncher.ui.theme.SettingsThemeMode> = dataStore.data.map { prefs ->
        prefs[SETTINGS_THEME_KEY]?.let { v -> com.bisc.flauncher.ui.theme.SettingsThemeMode.entries.firstOrNull { it.name == v } }
            ?: com.bisc.flauncher.ui.theme.SettingsThemeMode.LAUNCHER
    }

    suspend fun setSettingsThemeMode(mode: com.bisc.flauncher.ui.theme.SettingsThemeMode) {
        dataStore.edit { it[SETTINGS_THEME_KEY] = mode.name }
    }

    /** Keeps the launcher in portrait instead of turning with the device. */
    val lockPortrait: Flow<Boolean> = dataStore.data.map { it[LOCK_PORTRAIT_KEY] ?: false }

    suspend fun setLockPortrait(lock: Boolean) {
        dataStore.edit { it[LOCK_PORTRAIT_KEY] = lock }
    }

    /** Apps whose playback the music widget shows (package names); empty = every app. */
    val musicSources: Flow<Set<String>> = dataStore.data.map { it[MUSIC_SOURCES_KEY] ?: emptySet() }

    suspend fun setMusicSources(packages: Set<String>) {
        dataStore.edit { it[MUSIC_SOURCES_KEY] = packages }
    }

    /** Whether the music widget's large cover gets rounded corners (square by default). */
    val musicCoverRounded: Flow<Boolean> = dataStore.data.map { it[MUSIC_COVER_ROUNDED_KEY] ?: false }

    suspend fun setMusicCoverRounded(rounded: Boolean) {
        dataStore.edit { it[MUSIC_COVER_ROUNDED_KEY] = rounded }
    }

    /** Whether the page carousel wraps around: swiping past the last page lands on the first. */
    val carouselEndless: Flow<Boolean> = dataStore.data.map { it[CAROUSEL_ENDLESS_KEY] ?: false }

    suspend fun setCarouselEndless(endless: Boolean) {
        dataStore.edit { it[CAROUSEL_ENDLESS_KEY] = endless }
    }

    /** Where on the screen each swipe direction does what, for all Widgets pages and per page. */
    val swipeZones: Flow<com.bisc.flauncher.data.model.SwipeZoneSet> =
        dataStore.data.map { com.bisc.flauncher.data.model.SwipeZoneSet.fromJson(it[SWIPE_ZONES_KEY]) }

    suspend fun setSwipeZones(zones: com.bisc.flauncher.data.model.SwipeZoneSet) {
        dataStore.edit { it[SWIPE_ZONES_KEY] = zones.toJson() }
    }

    /** Gestures a page has set for itself; every other gesture there does what [gestureAction] says. */
    val pageGestures: Flow<Map<Long, Map<HomeGesture, GestureAction>>> =
        dataStore.data.map { prefs -> pageGesturesOf(prefs[PAGE_GESTURES_KEY]) }

    /** [action] for [gesture] on page [pageId] only; null gives it back what all pages start with. */
    suspend fun setPageGesture(pageId: Long, gesture: HomeGesture, action: GestureAction?) {
        dataStore.edit { prefs ->
            val all = pageGesturesOf(prefs[PAGE_GESTURES_KEY]).toMutableMap()
            val page = all[pageId].orEmpty().toMutableMap()
            if (action == null) page.remove(gesture) else page[gesture] = action
            if (page.isEmpty()) all.remove(pageId) else all[pageId] = page
            prefs[PAGE_GESTURES_KEY] = org.json.JSONObject().apply {
                all.forEach { (id, gestures) ->
                    put(id.toString(), org.json.JSONObject().apply {
                        gestures.forEach { (g, a) -> put(g.name, org.json.JSONObject().apply { put("type", a.type.name); a.payload?.let { put("payload", it) } }) }
                    })
                }
            }.toString()
        }
    }

    /** [gesture] the same on every page again: what all pages start with, no page's own. */
    suspend fun setGestureForAllPages(gesture: HomeGesture, action: GestureAction) {
        setGestureAction(gesture, action)
        pageGesturesOf(dataStore.data.first()[PAGE_GESTURES_KEY]).keys.forEach { setPageGesture(it, gesture, null) }
    }

    private fun pageGesturesOf(text: String?): Map<Long, Map<HomeGesture, GestureAction>> {
        if (text.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = org.json.JSONObject(text)
            json.keys().asSequence().mapNotNull { key ->
                val id = key.toLongOrNull() ?: return@mapNotNull null
                val page = json.optJSONObject(key) ?: return@mapNotNull null
                id to HomeGesture.entries.mapNotNull { g ->
                    val a = page.optJSONObject(g.name) ?: return@mapNotNull null
                    val type = GestureActionType.entries.firstOrNull { it.name == a.optString("type") } ?: return@mapNotNull null
                    g to GestureAction(type, a.optString("payload").takeIf { it.isNotEmpty() })
                }.toMap()
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    /** The same up and down: the last page of a column leads back to its first. */
    val carouselEndlessVertical: Flow<Boolean> = dataStore.data.map { it[CAROUSEL_ENDLESS_VERTICAL_KEY] ?: false }

    suspend fun setCarouselEndlessVertical(endless: Boolean) {
        dataStore.edit { it[CAROUSEL_ENDLESS_VERTICAL_KEY] = endless }
    }

    /** Whether the system keyboard shows itself immediately when search opens, vs. staying
     *  unfocused until the user taps the input field. */
    val searchKeyboardAutoOpen: Flow<Boolean> = dataStore.data.map { it[SEARCH_KEYBOARD_OPEN_KEY] ?: true }

    /** The keyboard does not learn from what is typed into the launcher's search fields. */
    val searchKeyboardNoLearning: Flow<Boolean> = dataStore.data.map { it[SEARCH_KEYBOARD_NO_LEARNING_KEY] ?: false }

    suspend fun setSearchKeyboardNoLearning(on: Boolean) {
        dataStore.edit { it[SEARCH_KEYBOARD_NO_LEARNING_KEY] = on }
    }

    suspend fun setSearchKeyboardAutoOpen(enabled: Boolean) {
        dataStore.edit { it[SEARCH_KEYBOARD_OPEN_KEY] = enabled }
    }

    /** The category rail of the search function on the left instead of the right. */
    val searchCategoryRailLeft: Flow<Boolean> = dataStore.data.map { it[SEARCH_CATEGORY_RAIL_LEFT_KEY] ?: false }

    suspend fun setSearchCategoryRailLeft(left: Boolean) {
        dataStore.edit { it[SEARCH_CATEGORY_RAIL_LEFT_KEY] = left }
    }

    /** Favorites picked by hand, as flattened component names, in their order. */
    val searchFavorites: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[SEARCH_FAVORITES_KEY].orEmpty().split('\n').filter { it.isNotBlank() }
    }

    suspend fun setSearchFavorites(components: List<String>) {
        dataStore.edit { it[SEARCH_FAVORITES_KEY] = components.distinct().joinToString("\n") }
    }

    suspend fun toggleSearchFavorite(component: String) {
        dataStore.edit { prefs ->
            val current = prefs[SEARCH_FAVORITES_KEY].orEmpty().split('\n').filter { it.isNotBlank() }
            prefs[SEARCH_FAVORITES_KEY] = (if (component in current) current - component else current + component).joinToString("\n")
        }
    }

    val searchFavoritesMode: Flow<com.bisc.flauncher.data.model.SearchFavoritesMode> = dataStore.data.map { prefs ->
        prefs[SEARCH_FAVORITES_MODE_KEY]?.let { v -> com.bisc.flauncher.data.model.SearchFavoritesMode.entries.firstOrNull { it.name == v } }
            ?: com.bisc.flauncher.data.model.SearchFavoritesMode.BOTH
    }

    suspend fun setSearchFavoritesMode(mode: com.bisc.flauncher.data.model.SearchFavoritesMode) {
        dataStore.edit { it[SEARCH_FAVORITES_MODE_KEY] = mode.name }
    }


    /** How often each app was opened from the launcher (search, App list, App grid), for automatic
     *  favorites. Only counts, kept on the phone. */
    val appLaunchCounts: Flow<Map<String, Int>> = dataStore.data.map { prefs ->
        runCatching {
            val json = org.json.JSONObject(prefs[APP_LAUNCH_COUNTS_KEY] ?: "{}")
            json.keys().asSequence().associateWith { json.getInt(it) }
        }.getOrDefault(emptyMap())
    }

    /** Notes a start. [count] false for apps the search leaves out: their time is kept (for the
     *  smart categories), but they don't climb the favorites. */
    suspend fun recordAppLaunch(component: String, count: Boolean = true) {
        dataStore.edit { prefs ->
            if (count) {
                val json = runCatching { org.json.JSONObject(prefs[APP_LAUNCH_COUNTS_KEY] ?: "{}") }.getOrDefault(org.json.JSONObject())
                json.put(component, json.optInt(component) + 1)
                prefs[APP_LAUNCH_COUNTS_KEY] = json.toString()
            }
            val last = runCatching { org.json.JSONObject(prefs[APP_LAST_LAUNCH_KEY] ?: "{}") }.getOrDefault(org.json.JSONObject())
            last.put(component, System.currentTimeMillis())
            prefs[APP_LAST_LAUNCH_KEY] = last.toString()
            if (prefs[LAUNCH_TRACKING_SINCE_KEY] == null) prefs[LAUNCH_TRACKING_SINCE_KEY] = System.currentTimeMillis()
        }
    }

    /** Where the Categories page's Dock of categories sits: "BOTTOM" (the default), "TOP", "LEFT" or
     *  "RIGHT". The rail of before ("SIDE") becomes the Dock on its side. */
    val categoriesBar: Flow<String> = dataStore.data.map {
        when (val v = it[CATEGORIES_BAR_KEY]) {
            "BOTTOM", "TOP", "LEFT", "RIGHT" -> v
            "SIDE" -> if (it[CATEGORIES_BAR_LEFT_KEY] == true) "LEFT" else "RIGHT"
            else -> "BOTTOM"
        }
    }

    suspend fun setCategoriesBar(bar: String) {
        dataStore.edit { it[CATEGORIES_BAR_KEY] = bar }
    }

    /** Beside a Dock on the side: the members as a list instead of a grid. */
    val categoriesSideList: Flow<Boolean> = dataStore.data.map { it[CATEGORIES_SIDE_LIST_KEY] ?: false }

    suspend fun setCategoriesSideList(list: Boolean) {
        dataStore.edit { it[CATEGORIES_SIDE_LIST_KEY] = list }
    }

    /** Whether a place that shows categories by name (now only "page") puts their
     *  symbols in front. Off by default: a symbol is a category's face as a tile. */
    fun categorySymbolsIn(place: String): Flow<Boolean> = dataStore.data.map { it[booleanPreferencesKey("category_symbols_$place")] ?: false }

    suspend fun setCategorySymbolsIn(place: String, show: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("category_symbols_$place")] = show }
    }

    /** Whether found folders in the search function show their own symbol; off = a plain folder. On by default. */
    val folderIconsInSearch: Flow<Boolean> = dataStore.data.map { it[booleanPreferencesKey("folder_icons_search")] ?: true }

    suspend fun setFolderIconsInSearch(show: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("folder_icons_search")] = show }
    }

    /** Whether a place that shows categories by name shows how much is in them. On by default. */

    val categoriesPageLook: Flow<com.bisc.flauncher.data.model.CategoriesPageLook> = dataStore.data.map { p ->
        fun look(prefix: String) = if (p[elementFillModeKeyEnum(prefix)] == null) null else readElementAppearance(p, prefix, ElementAppearance(), null)
        com.bisc.flauncher.data.model.CategoriesPageLook(
            field = look(CATEGORIES_FIELD_LOOK), fieldCorner = p[CATEGORIES_FIELD_CORNER_KEY],
            chip = look(CATEGORIES_CHIP_LOOK), chipCorner = p[CATEGORIES_CHIP_CORNER_KEY],
            card = look(CATEGORIES_CARD_LOOK), cardCorner = p[CATEGORIES_CARD_CORNER_KEY],
            labels = p[CATEGORIES_LABELS_KEY] ?: true,
            barLabels = p[CATEGORIES_BAR_LABELS_KEY] ?: false,
            barBackground = p[CATEGORIES_BAR_BACK_KEY] ?: true
        )
    }

    /** Writes the whole look of the Categories page; a null part goes back to automatic. */
    suspend fun setCategoriesPageLook(look: com.bisc.flauncher.data.model.CategoriesPageLook) {
        setElementAppearanceByName(CATEGORIES_FIELD_LOOK, look.field)
        setElementAppearanceByName(CATEGORIES_CHIP_LOOK, look.chip)
        setElementAppearanceByName(CATEGORIES_CARD_LOOK, look.card)
        dataStore.edit { p ->
            fun put(key: androidx.datastore.preferences.core.Preferences.Key<Int>, value: Int?) { if (value == null) p.remove(key) else p[key] = value.coerceIn(0, 100) }
            put(CATEGORIES_FIELD_CORNER_KEY, look.fieldCorner)
            put(CATEGORIES_CHIP_CORNER_KEY, look.chipCorner)
            put(CATEGORIES_CARD_CORNER_KEY, look.cardCorner)
            p[CATEGORIES_LABELS_KEY] = look.labels
            p[CATEGORIES_BAR_LABELS_KEY] = look.barLabels
            p[CATEGORIES_BAR_BACK_KEY] = look.barBackground
        }
    }

    val categoriesShowSearch: Flow<Boolean> = dataStore.data.map { it[CATEGORIES_SHOW_SEARCH_KEY] ?: true }

    suspend fun setCategoriesShowSearch(show: Boolean) {
        dataStore.edit { it[CATEGORIES_SHOW_SEARCH_KEY] = show }
    }

    /** Colors a design gives to categories without one of their own; empty = the accent. */
    val categoryPalette: Flow<List<Int>> = dataStore.data.map { prefs ->
        prefs[CATEGORY_PALETTE_KEY].orEmpty().split(',').mapNotNull { it.trim().toLongOrNull(16)?.toInt() }
    }

    suspend fun setCategoryPalette(colors: List<Int>?) {
        dataStore.edit {
            if (colors.isNullOrEmpty()) it.remove(CATEGORY_PALETTE_KEY)
            else it[CATEGORY_PALETTE_KEY] = colors.joinToString(",") { c -> Integer.toHexString(c) }
        }
    }

    /** Every Categories widget's own choice, by [com.bisc.flauncher.data.model.CategoryWidgetConfig.keyFor]. */
    val categoryWidgetConfigs: Flow<Map<String, com.bisc.flauncher.data.model.CategoryWidgetConfig>> = dataStore.data.map { prefs ->
        runCatching {
            val json = org.json.JSONObject(prefs[CATEGORY_WIDGETS_KEY] ?: "{}")
            json.keys().asSequence().associateWith { com.bisc.flauncher.data.model.CategoryWidgetConfig.fromJson(json.optJSONObject(it)) }
        }.getOrDefault(emptyMap())
    }

    suspend fun setCategoryWidgetConfig(key: String, config: com.bisc.flauncher.data.model.CategoryWidgetConfig) {
        dataStore.edit { prefs ->
            val json = runCatching { org.json.JSONObject(prefs[CATEGORY_WIDGETS_KEY] ?: "{}") }.getOrDefault(org.json.JSONObject())
            json.put(key, config.toJson())
            prefs[CATEGORY_WIDGETS_KEY] = json.toString()
        }
    }

    /** When each app was last opened from the launcher. Stays on the phone, like the counts. */
    val appLastLaunches: Flow<Map<String, Long>> = dataStore.data.map { prefs ->
        runCatching {
            val json = org.json.JSONObject(prefs[APP_LAST_LAUNCH_KEY] ?: "{}")
            json.keys().asSequence().associateWith { json.getLong(it) }
        }.getOrDefault(emptyMap())
    }

    /** Since when launches are noted; an app not opened since then counts from this moment. */
    val launchTrackingSince: Flow<Long?> = dataStore.data.map { it[LAUNCH_TRACKING_SINCE_KEY] }

    suspend fun ensureLaunchTrackingSince() {
        dataStore.edit { if (it[LAUNCH_TRACKING_SINCE_KEY] == null) it[LAUNCH_TRACKING_SINCE_KEY] = System.currentTimeMillis() }
    }

    /** Own corners of the App list's search button and its A-Z rail; null = the general roundness. */
    val appListSearchButtonCornerPercent: Flow<Int?> = dataStore.data.map { it[APP_LIST_SEARCH_BUTTON_CORNER_KEY] }
    val alphabetRailCornerPercent: Flow<Int?> = dataStore.data.map { it[ALPHABET_RAIL_CORNER_KEY] }

    /** The look and corners new widgets and element boxes start with: the active design's, or
     *  Freiraum's default for the mode ([isDark]). */
    suspend fun newPartLook(widget: Boolean, isDark: Boolean): ElementAppearance =
        elementAppearanceOrNull(if (widget) NEW_WIDGET_LOOK else NEW_BOX_LOOK)
            ?: com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor(isDark)

    /** The look and corners new element boxes get, kept up to date: the Categories page and its
     *  widget draw their cards with it, so they look like the element boxes. */
    val boxLook: Flow<Pair<ElementAppearance, Int>> = kotlinx.coroutines.flow.combine(dataStore.data, theme) { prefs, themePref ->
        val look = if (prefs[elementFillModeKeyEnum(NEW_BOX_LOOK)] == null) com.bisc.flauncher.ui.theme.defaultBoxAppearanceFor(themePref.isDark(context))
            else readElementAppearance(prefs, NEW_BOX_LOOK, ElementAppearance(), null)
        look to (prefs[NEW_BOX_CORNER_KEY] ?: prefs[DEFAULT_CORNER_RADIUS_PERCENT_KEY] ?: com.bisc.flauncher.ui.theme.DEFAULT_CORNER_RADIUS_PERCENT)
    }

    suspend fun newPartCorner(widget: Boolean): Int? = dataStore.data.first()[if (widget) NEW_WIDGET_CORNER_KEY else NEW_BOX_CORNER_KEY]

    suspend fun setNewPartLooks(box: ElementAppearance?, widget: ElementAppearance?, boxCorner: Int?, widgetCorner: Int?) {
        setElementAppearanceByName(NEW_BOX_LOOK, box)
        setElementAppearanceByName(NEW_WIDGET_LOOK, widget)
        dataStore.edit {
            if (boxCorner == null) it.remove(NEW_BOX_CORNER_KEY) else it[NEW_BOX_CORNER_KEY] = boxCorner
            if (widgetCorner == null) it.remove(NEW_WIDGET_CORNER_KEY) else it[NEW_WIDGET_CORNER_KEY] = widgetCorner
        }
    }

    /** The border and text color every part follows unless it has its own (Colors & corners →
     *  Everything); null = they adapt to the background, light on dark and dark on light. */
    val baseLook: Flow<ElementAppearance?> = customElementAppearanceFor(BASE_LOOK, ElementAppearance())

    suspend fun setBaseLook(look: ElementAppearance?) = setElementAppearanceByName(BASE_LOOK, look)

    val baseBorderColor: Flow<Int?> = dataStore.data.map { it[BASE_BORDER_COLOR_KEY] }
    val baseContentColor: Flow<Int?> = dataStore.data.map { it[BASE_CONTENT_COLOR_KEY] }

    suspend fun setBaseColors(border: Int?, content: Int?) = dataStore.edit { p ->
        if (border == null) p.remove(BASE_BORDER_COLOR_KEY) else p[BASE_BORDER_COLOR_KEY] = border
        if (content == null) p.remove(BASE_CONTENT_COLOR_KEY) else p[BASE_CONTENT_COLOR_KEY] = content
    }

    /** The look new element boxes (and the Categories page's cards) or new widgets get. */
    suspend fun setNewPartLook(widget: Boolean, look: ElementAppearance) = setElementAppearanceByName(if (widget) NEW_WIDGET_LOOK else NEW_BOX_LOOK, look)

    suspend fun setNewPartCorner(widget: Boolean, corner: Int) = dataStore.edit { it[if (widget) NEW_WIDGET_CORNER_KEY else NEW_BOX_CORNER_KEY] = corner }

    /** Corners were once a share of each part's shorter side for widgets, element boxes and the
     *  search button; now every part uses one scale. True once, to convert what is stored. */
    suspend fun consumeCornerScaleChange(): Boolean {
        if (dataStore.data.first()[CORNER_SCALE_KEY] == true) return false
        dataStore.edit { prefs ->
            prefs[CORNER_SCALE_KEY] = true
            prefs[APP_LIST_SEARCH_BUTTON_CORNER_KEY]?.let { prefs[APP_LIST_SEARCH_BUTTON_CORNER_KEY] = (it * 2).coerceAtMost(100) }
            prefs[NEW_BOX_CORNER_KEY]?.let { prefs[NEW_BOX_CORNER_KEY] = (it * 2).coerceAtMost(100) }
            prefs[NEW_WIDGET_CORNER_KEY]?.let { prefs[NEW_WIDGET_CORNER_KEY] = if (it <= 10) 80 else (it * 2).coerceAtMost(100) }
        }
        return true
    }

    /** How much height the open keyboard took from the search function's results last time (px). */
    val searchKeyboardOverlapPx: Flow<Int> = dataStore.data.map { it[SEARCH_KEYBOARD_OVERLAP_KEY] ?: 0 }

    suspend fun setSearchKeyboardOverlapPx(px: Int) {
        dataStore.edit { it[SEARCH_KEYBOARD_OVERLAP_KEY] = px }
    }

    /** The opened folder card's corners, 0-100 % of its full rounding. */
    val folderCornerPercent: Flow<Int> = dataStore.data.map { it[FOLDER_CORNER_KEY] ?: 100 }

    suspend fun setFolderCornerPercent(percent: Int) {
        dataStore.edit { it[FOLDER_CORNER_KEY] = percent.coerceIn(0, 100) }
    }

    suspend fun setAppListSearchButtonCornerPercent(percent: Int) {
        dataStore.edit { it[APP_LIST_SEARCH_BUTTON_CORNER_KEY] = percent.coerceIn(0, 100) }
    }

    /** Corners of the App list's own search field; null = like the search function field. */
    val appListFieldCornerPercent: Flow<Int?> = dataStore.data.map { it[APP_LIST_FIELD_CORNER_KEY] }

    suspend fun setAppListFieldCornerPercent(percent: Int) {
        dataStore.edit { it[APP_LIST_FIELD_CORNER_KEY] = percent.coerceIn(0, 100) }
    }

    /** Corners of the App grid's search field; null = like the search function field. */
    val appGridFieldCornerPercent: Flow<Int?> = dataStore.data.map { it[APP_GRID_FIELD_CORNER_KEY] }

    suspend fun setAppGridFieldCornerPercent(percent: Int) {
        dataStore.edit { it[APP_GRID_FIELD_CORNER_KEY] = percent.coerceIn(0, 100) }
    }

    suspend fun setAlphabetRailCornerPercent(percent: Int) {
        dataStore.edit { it[ALPHABET_RAIL_CORNER_KEY] = percent.coerceIn(0, 100) }
    }

    /** Null = follow the global default corner roundness. */
    val searchBarCornerRadiusPercent: Flow<Int?> = dataStore.data.map { it[SEARCH_BAR_CORNER_RADIUS_KEY] }

    suspend fun setSearchBarCornerRadiusPercent(percent: Int) {
        dataStore.edit { it[SEARCH_BAR_CORNER_RADIUS_KEY] = percent }
    }

    /** The input field inside the search bar; null = automatic, against the bar's own color. */
    val searchFieldAppearance: Flow<ElementAppearance?> = customElementAppearanceFor("search_field", ElementAppearance(borderEnabled = true))

    suspend fun setSearchFieldAppearance(appearance: ElementAppearance) = setElementAppearanceFor("search_field", appearance)

    suspend fun resetSearchFieldAppearance() = resetElementAppearanceFor("search_field")

    /** The search function's category rail; null = the same look as the search field. */
    val searchRailAppearance: Flow<ElementAppearance?> = customElementAppearanceFor(SEARCH_RAIL_PREFIX, ElementAppearance(borderEnabled = true))

    suspend fun setSearchRailAppearance(appearance: ElementAppearance) = setElementAppearanceFor(SEARCH_RAIL_PREFIX, appearance)

    suspend fun resetSearchRailAppearance() = resetElementAppearanceFor(SEARCH_RAIL_PREFIX)

    /** Null = same roundness as the search field. */
    val searchRailCornerRadiusPercent: Flow<Int?> = dataStore.data.map { it[SEARCH_RAIL_CORNER_RADIUS_KEY] }

    suspend fun setSearchRailCornerRadiusPercent(percent: Int) {
        dataStore.edit { it[SEARCH_RAIL_CORNER_RADIUS_KEY] = percent.coerceIn(0, 100) }
    }

    /** Null = same roundness as the search bar. */
    val searchFieldCornerRadiusPercent: Flow<Int?> = dataStore.data.map { it[SEARCH_FIELD_CORNER_RADIUS_KEY] }

    suspend fun setSearchFieldCornerRadiusPercent(percent: Int) {
        dataStore.edit { it[SEARCH_FIELD_CORNER_RADIUS_KEY] = percent }
    }

    // ---- Search bars: per place the field and the bar around it, see SearchBars ----

    /** Where a place's field look is stored; the search function and the App grid keep their old names. */
    fun searchFieldName(place: String) = when (place) {
        SearchBars.TEXT -> "search_field"
        SearchBars.GRID -> "app_grid_search_bar"
        else -> "${place}_search_field"
    }

    fun searchPanelName(place: String) = "${place}_search_panel"

    private fun searchFieldCornerKey(place: String) = when (place) {
        SearchBars.TEXT -> SEARCH_FIELD_CORNER_RADIUS_KEY
        SearchBars.GRID -> APP_GRID_FIELD_CORNER_KEY
        else -> intPreferencesKey("${place}_search_field_corner")
    }

    private fun searchPanelCornerKey(place: String) = intPreferencesKey("${place}_search_panel_corner")
    private fun searchPanelShownKey(place: String) = booleanPreferencesKey("${place}_search_panel_shown")

    fun searchBarLook(place: String): Flow<SearchBarLook> = dataStore.data.map { prefs ->
        fun look(name: String) = if (prefs[elementFillModeKeyEnum(name)] == null) null
            else readElementAppearance(prefs, name, ElementAppearance(borderEnabled = true), null)
        SearchBarLook(
            field = look(searchFieldName(place)),
            fieldCorner = prefs[searchFieldCornerKey(place)],
            panelShown = prefs[searchPanelShownKey(place)] ?: true,
            panel = look(searchPanelName(place)),
            panelCorner = prefs[searchPanelCornerKey(place)]
        )
    }.distinctUntilChanged()

    suspend fun setSearchBarLook(place: String, look: SearchBarLook) {
        setElementAppearanceByName(searchFieldName(place), look.field)
        setElementAppearanceByName(searchPanelName(place), look.panel)
        dataStore.edit { prefs ->
            look.fieldCorner?.let { prefs[searchFieldCornerKey(place)] = it.coerceIn(0, 100) } ?: prefs.remove(searchFieldCornerKey(place))
            look.panelCorner?.let { prefs[searchPanelCornerKey(place)] = it.coerceIn(0, 100) } ?: prefs.remove(searchPanelCornerKey(place))
            prefs[searchPanelShownKey(place)] = look.panelShown
        }
    }

    /** The field in a page's Dock: its own parts, the rest from the shared one designs set. */
    fun dockFieldLook(pageId: Long): Flow<SearchBarLook> =
        combine(searchBarLook(SearchBars.dockOf(pageId)), searchBarLook(SearchBars.DOCK)) { own, shared ->
            own.copy(field = own.field ?: shared.field, fieldCorner = own.fieldCorner ?: shared.fieldCorner)
        }.distinctUntilChanged()

    /** A new page's Dock field starts like the one of the page it was copied from. */
    suspend fun copyDockField(fromPageId: Long, pageId: Long) {
        setSearchBarLook(SearchBars.dockOf(pageId), searchBarLook(SearchBars.dockOf(fromPageId)).first())
        dataStore.edit { prefs ->
            val key = stringPreferencesKey("search_scope_${SearchScopes.dockOf(fromPageId)}")
            prefs[key]?.let { prefs[stringPreferencesKey("search_scope_${SearchScopes.dockOf(pageId)}")] = it }
        }
    }

    /** The page's Dock field follows the shared one again. */
    suspend fun resetDockFieldLook(pageId: Long) = setSearchBarLook(SearchBars.dockOf(pageId), SearchBarLook())

    /** The field in place of the Dock used to follow the search function's; it keeps that look as its own. */
    suspend fun migrateDockSearchField() {
        val marker = booleanPreferencesKey("dock_search_field_migrated")
        if (dataStore.data.first()[marker] == true) return
        val text = searchBarLook(SearchBars.TEXT).first()
        val dock = searchBarLook(SearchBars.DOCK).first()
        if (dock.field == null && dock.fieldCorner == null) setSearchBarLook(SearchBars.DOCK, dock.copy(field = text.field, fieldCorner = text.fieldCorner))
        dataStore.edit { it[marker] = true }
    }

    /** One corner for every place's field or bar, from "All parts". */
    suspend fun setSearchCornersEverywhere(field: Int?, panel: Int?) {
        dataStore.edit { prefs ->
            SearchBars.PLACES.forEach { place ->
                field?.let { prefs[searchFieldCornerKey(place)] = it.coerceIn(0, 100) }
                panel?.let { prefs[searchPanelCornerKey(place)] = it.coerceIn(0, 100) }
            }
        }
    }

    /** The app list's own search field; null = same look as its search button. */
    val appListSearchFieldAppearance: Flow<ElementAppearance?> =
        customElementAppearanceFor("app_list_search_field", ElementAppearance(borderEnabled = true))

    suspend fun setAppListSearchFieldAppearance(appearance: ElementAppearance) = setElementAppearanceFor("app_list_search_field", appearance)

    suspend fun resetAppListSearchFieldAppearance() = resetElementAppearanceFor("app_list_search_field")

    /** The search result cards' own look: null until customized. */
    val searchResultsAppearance: Flow<ElementAppearance?> = customElementAppearanceFor(SEARCH_RESULTS_PREFIX, ElementAppearance())

    suspend fun setSearchResultsAppearance(appearance: ElementAppearance) = setElementAppearanceFor(SEARCH_RESULTS_PREFIX, appearance)

    /** The bubble and magnifier of the category rail; null = like the result cards. */
    val searchRailBubbleAppearance: Flow<ElementAppearance?> = customElementAppearanceFor("search_rail_bubble", ElementAppearance())

    suspend fun setSearchRailBubbleAppearance(appearance: ElementAppearance) = setElementAppearanceFor("search_rail_bubble", appearance)

    suspend fun resetSearchRailBubbleAppearance() = resetElementAppearanceFor("search_rail_bubble")

    /** The bubble beside the A-Z rail while scrubbing the App list; null = the accent color. */
    val appListScrollBubbleAppearance: Flow<ElementAppearance?> = customElementAppearanceFor("app_list_scroll_bubble", ElementAppearance())

    suspend fun setAppListScrollBubbleAppearance(appearance: ElementAppearance?) = setElementAppearanceByName("app_list_scroll_bubble", appearance)

    /** The look of the launcher's popup menus (long press on an app and the like); null = automatic. */
    val menuAppearance: Flow<ElementAppearance?> = customElementAppearanceFor("app_menu", ElementAppearance())

    /** Corners of the popup menus; null = slightly rounded (85). */
    val menuCornerPercent: Flow<Int?> = dataStore.data.map { it[MENU_CORNER_KEY] }

    suspend fun setMenuCornerPercent(percent: Int) {
        dataStore.edit { it[MENU_CORNER_KEY] = percent.coerceIn(0, 100) }
    }

    suspend fun resetSearchResultsAppearance() = resetElementAppearanceFor(SEARCH_RESULTS_PREFIX)

    /** Off by default: the cards keep the same fine side margin as every other element. */
    /** Whether the search bar sits at the bottom, above the keyboard, instead of at the top. */
    val searchBarAtBottom: Flow<Boolean> = dataStore.data.map { it[SEARCH_BAR_AT_BOTTOM_KEY] ?: false }

    suspend fun setSearchBarAtBottom(show: Boolean) {
        dataStore.edit { it[SEARCH_BAR_AT_BOTTOM_KEY] = show }
    }

    /** Whether the search bar shows the category symbols. */
    val searchBarShowCategories: Flow<Boolean> = dataStore.data.map { it[SEARCH_BAR_SHOW_CATEGORIES_KEY] ?: true }

    suspend fun setSearchBarShowCategories(show: Boolean) {
        dataStore.edit { it[SEARCH_BAR_SHOW_CATEGORIES_KEY] = show }
    }


    val searchResultsEdgeToEdge: Flow<Boolean> = dataStore.data.map { it[SEARCH_RESULTS_EDGE_TO_EDGE_KEY] ?: false }

    /** Search results as sections (a heading over each, apps in a box, the rest as rows) instead of cards. */
    val searchResultsSections: Flow<Boolean> = dataStore.data.map { it[SEARCH_RESULTS_SECTIONS_KEY] ?: false }

    suspend fun setSearchResultsSections(on: Boolean) {
        dataStore.edit { it[SEARCH_RESULTS_SECTIONS_KEY] = on }
    }

    /** How apps look as rows at [place], see [com.bisc.flauncher.data.model.AppRowPlaces]. */
    fun appRowLook(place: String): Flow<com.bisc.flauncher.data.model.AppRowLook> = dataStore.data.map { prefs ->
        com.bisc.flauncher.data.model.AppRowLook(
            lead = com.bisc.flauncher.data.model.appRowLeadOf(prefs[stringPreferencesKey("${place}_row_lead")]),
            lines = prefs[booleanPreferencesKey("${place}_row_lines")] ?: false
        )
    }

    suspend fun setAppRowLook(place: String, look: com.bisc.flauncher.data.model.AppRowLook) {
        dataStore.edit {
            it[stringPreferencesKey("${place}_row_lead")] = look.lead.name
            it[booleanPreferencesKey("${place}_row_lines")] = look.lines
        }
    }

    /** The search's app results as a list instead of tiles. */
    val searchAppsAsList: Flow<Boolean> = dataStore.data.map { it[SEARCH_APPS_AS_LIST_KEY] ?: false }

    suspend fun setSearchAppsAsList(on: Boolean) {
        dataStore.edit { it[SEARCH_APPS_AS_LIST_KEY] = on }
    }

    suspend fun setSearchResultsEdgeToEdge(edgeToEdge: Boolean) {
        dataStore.edit { it[SEARCH_RESULTS_EDGE_TO_EDGE_KEY] = edgeToEdge }
    }

    /** Null = fully rounded, the cards' original look. */
    val searchResultsCornerRadiusPercent: Flow<Int?> = dataStore.data.map { it[SEARCH_RESULTS_CORNER_RADIUS_KEY] }

    suspend fun setSearchResultsCornerRadiusPercent(percent: Int) {
        dataStore.edit { it[SEARCH_RESULTS_CORNER_RADIUS_KEY] = percent }
    }

    /** Keyboard extension: a slim rounded strip drawn right above the system keyboard, colored to
     *  match it, so the keyboard appears to have rounded top corners. Off by default. */
    val searchKeyboardCapEnabled: Flow<Boolean> = dataStore.data.map { it[SEARCH_KEYBOARD_CAP_ENABLED_KEY] ?: false }

    val searchKeyboardCapColor: Flow<Int> = dataStore.data.map { it[SEARCH_KEYBOARD_CAP_COLOR_KEY] ?: DEFAULT_KEYBOARD_CAP_COLOR }

    val searchKeyboardCapCornerRadiusPercent: Flow<Int> = dataStore.data.map { it[SEARCH_KEYBOARD_CAP_CORNER_RADIUS_KEY] ?: 100 }

    suspend fun setSearchKeyboardCapEnabled(enabled: Boolean) {
        dataStore.edit { it[SEARCH_KEYBOARD_CAP_ENABLED_KEY] = enabled }
    }

    suspend fun setSearchKeyboardCapColor(color: Int) {
        dataStore.edit { it[SEARCH_KEYBOARD_CAP_COLOR_KEY] = color }
    }

    suspend fun setSearchKeyboardCapCornerRadiusPercent(percent: Int) {
        dataStore.edit { it[SEARCH_KEYBOARD_CAP_CORNER_RADIUS_KEY] = percent }
    }

    /** A small arrow in the keyboard extension strip; tapping the strip then closes the keyboard. */
    val searchKeyboardCapArrow: Flow<Boolean> = dataStore.data.map { it[SEARCH_KEYBOARD_CAP_ARROW_KEY] ?: false }

    /** The "Only …" note of a narrowed search sits in the keyboard strip instead of above it. */
    val searchScopeInCap: Flow<Boolean> = dataStore.data.map { it[booleanPreferencesKey("search_scope_in_cap")] ?: false }

    suspend fun setSearchScopeInCap(on: Boolean) {
        dataStore.edit { it[booleanPreferencesKey("search_scope_in_cap")] = on }
    }

    suspend fun setSearchKeyboardCapArrow(enabled: Boolean) {
        dataStore.edit { it[SEARCH_KEYBOARD_CAP_ARROW_KEY] = enabled }
    }

    /** The engines of the web result in order; the first one is used with a tap on the card. */
    val searchEngines: Flow<List<WebEngine>> = dataStore.data.map { prefs ->
        prefs[SEARCH_ENGINES_KEY]?.let { WebEngine.fromJson(it) }?.takeIf { it.isNotEmpty() }
            ?: WebEngine.fromLegacy(prefs[SEARCH_ENGINE_KEY], prefs[SEARCH_ENGINE_CUSTOM_URL_KEY])
    }

    suspend fun setSearchEngines(engines: List<WebEngine>) {
        dataStore.edit { it[SEARCH_ENGINES_KEY] = WebEngine.toJson(engines) }
    }

    val searchIncluded: Flow<Set<SearchCategory>> = dataStore.data.map { prefs ->
        SearchCategory.entries.filter { c ->
            prefs[searchIncludeKey(c.storageKey)] ?: c.legacyKey?.let { prefs[searchIncludeKey(it)] } ?: true
        }.toSet()
    }


    /** Each category: searched with every query, and shown in the rail. Neither = off. Both are
     *  set together here; categories removed by older versions count as off. */
    val searchCategoryModes: Flow<Map<SearchCategory, CategoryMode>> = dataStore.data.map { prefs ->
        val removed = prefs[SEARCH_REMOVED_KEY].orEmpty().split(',').toSet()
        val railHidden = prefs[SEARCH_RAIL_HIDDEN_KEY].orEmpty().split(',').toSet()
        SearchCategory.entries.associateWith { c ->
            val off = c.name in removed
            CategoryMode(
                search = !off && (prefs[searchIncludeKey(c.storageKey)] ?: c.legacyKey?.let { prefs[searchIncludeKey(it)] } ?: true),
                rail = !off && c.name !in railHidden
            )
        }
    }

    /** Categories left out of the rail (and the ones older versions removed). */
    val searchRailHidden: Flow<Set<SearchCategory>> = searchCategoryModes.map { modes -> modes.filterValues { !it.rail }.keys }

    suspend fun setSearchCategoryModes(modes: Map<SearchCategory, CategoryMode>) {
        dataStore.edit { prefs ->
            val removed = prefs[SEARCH_REMOVED_KEY].orEmpty().split(',').filter { it.isNotBlank() }.toMutableSet()
            val railHidden = prefs[SEARCH_RAIL_HIDDEN_KEY].orEmpty().split(',').filter { it.isNotBlank() }.toMutableSet()
            modes.forEach { (c, mode) ->
                removed -= c.name
                prefs[searchIncludeKey(c.storageKey)] = mode.search
                if (mode.rail) railHidden -= c.name else railHidden += c.name
            }
            prefs[SEARCH_REMOVED_KEY] = removed.joinToString(",")
            prefs[SEARCH_RAIL_HIDDEN_KEY] = railHidden.joinToString(",")
        }
    }

    /** What the search of one entry point ([SearchScopes]) looks in; null = everything the search function searches. */
    fun searchScope(entry: String): Flow<Set<SearchCategory>?> = dataStore.data.map { prefs ->
        val stored = prefs[stringPreferencesKey("search_scope_$entry")]
            ?: if (SearchScopes.isDock(entry)) prefs[stringPreferencesKey("search_scope_${SearchScopes.HOME}")] else null
        when {
            stored == null -> SearchScopes.default(entry)
            stored == SearchScopes.ALL -> null
            else -> stored.split(',').mapNotNull { n -> SearchCategory.entries.firstOrNull { it.name == n } }.toSet().ifEmpty { null }
        }
    }

    suspend fun setSearchScope(entry: String, scope: Set<SearchCategory>?) {
        dataStore.edit { it[stringPreferencesKey("search_scope_$entry")] = scope?.takeIf { s -> s.isNotEmpty() }?.joinToString(",") { c -> c.name } ?: SearchScopes.ALL }
    }

    /** Categories removed entirely: not searched and not shown in the search bar. */
    val searchRemoved: Flow<Set<SearchCategory>> = dataStore.data.map { prefs ->
        prefs[SEARCH_REMOVED_KEY].orEmpty().split(',').mapNotNull { name -> SearchCategory.entries.firstOrNull { it.name == name } }.toSet()
    }


    val searchCategoryOrder: Flow<List<SearchCategory>> = dataStore.data.map { prefs ->
        // Categories that were split later replace their old entry in place.
        val names = prefs[SEARCH_CATEGORY_ORDER_KEY].orEmpty().split(',')
        val saved = names.flatMap { name ->
            when (name) {
                "DOCUMENTS" -> listOf(SearchCategory.WEBSITES)
                // Only for orders saved before folders had their own entry.
                "APPS" -> if ("FOLDERS" in names) listOf(SearchCategory.APPS) else listOf(SearchCategory.APPS, SearchCategory.FOLDERS)
                // The e-mail command's slot went to the launcher's own settings.
                "EMAIL" -> listOf(SearchCategory.LAUNCHER_SETTINGS)
                else -> listOfNotNull(SearchCategory.entries.firstOrNull { it.name == name })
            }
        }
        // Favorites came later and belong on top.
        val favoritesFirst = if (SearchCategory.FAVORITES.name in names) emptyList() else listOf(SearchCategory.FAVORITES)
        // Action buttons and widgets came later too: before the web and the AI, which stay last.
        val later = if (saved.isEmpty()) emptyList() else listOf(SearchCategory.ACTIONS, SearchCategory.WIDGETS).filter { it.name !in names }
        val cut = saved.indexOfFirst { it == SearchCategory.WEB || it == SearchCategory.AI }.let { if (it < 0) saved.size else it }
        (favoritesFirst + saved.take(cut) + later + saved.drop(cut) + SearchCategory.entries).distinct()
    }

    suspend fun setSearchCategoryOrder(order: List<SearchCategory>) {
        dataStore.edit { it[SEARCH_CATEGORY_ORDER_KEY] = order.joinToString(",") { c -> c.name } }
    }

    /** Per-category icon color override, used everywhere a [SearchCategory]'s icon appears (the
     *  search filter row, each result card's header, the category reorder list in settings) - null
     *  means "use [com.bisc.flauncher.ui.home.search.defaultColor]". */
    fun categoryColor(category: SearchCategory): Flow<Int?> = dataStore.data.map { it[categoryColorKey(category)] }

    suspend fun setCategoryColor(category: SearchCategory, color: Int) {
        dataStore.edit { it[categoryColorKey(category)] = color }
    }

    private fun categoryColorKey(category: SearchCategory) = intPreferencesKey("category_color_${category.storageKey}")

    /** A symbol chosen for a category (see CategoryIconChoices); null = its own. */
    fun categoryIcon(category: SearchCategory): Flow<String?> = dataStore.data.map { it[categoryIconKey(category)] }

    suspend fun setCategoryIcon(category: SearchCategory, icon: String?) {
        dataStore.edit { if (icon == null) it.remove(categoryIconKey(category)) else it[categoryIconKey(category)] = icon }
    }

    private fun categoryIconKey(category: SearchCategory) = stringPreferencesKey("category_icon_${category.storageKey}")

    /** The AI apps of the AI result in order, by package; the first one is used with a tap. */
    val searchAiApps: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[SEARCH_AI_APPS_KEY]?.split('\n')?.filter { it.isNotBlank() } ?: listOfNotNull(prefs[SEARCH_AI_APP_KEY])
    }

    suspend fun setSearchAiApps(packages: List<String>) {
        dataStore.edit { it[SEARCH_AI_APPS_KEY] = packages.distinct().joinToString("\n") }
    }

    val searchBrowserApp: Flow<String?> = dataStore.data.map { it[SEARCH_BROWSER_APP_KEY] }

    suspend fun setSearchBrowserApp(packageName: String?) {
        dataStore.edit { if (packageName == null) it.remove(SEARCH_BROWSER_APP_KEY) else it[SEARCH_BROWSER_APP_KEY] = packageName }
    }

    val searchMapsApp: Flow<String?> = dataStore.data.map { it[SEARCH_MAPS_APP_KEY] }

    /** The web search's own browser; null = the default browser. */
    val webSearchBrowserApp: Flow<String?> = dataStore.data.map { it[WEB_SEARCH_BROWSER_APP_KEY] }

    suspend fun setWebSearchBrowserApp(packageName: String?) {
        dataStore.edit { if (packageName == null) it.remove(WEB_SEARCH_BROWSER_APP_KEY) else it[WEB_SEARCH_BROWSER_APP_KEY] = packageName }
    }

    /** The map search's own app; null = the default maps app. */
    val mapSearchApp: Flow<String?> = dataStore.data.map { it[MAP_SEARCH_APP_KEY] }

    /** The basic settings' tile look of one kind (website, place, action, folder, category), as JSON. */
    fun tileLook(kind: String): Flow<String?> = dataStore.data.map { it[stringPreferencesKey("tile_look_$kind")] }

    suspend fun setTileLook(kind: String, json: String?) {
        val key = stringPreferencesKey("tile_look_$kind")
        dataStore.edit { if (json == null) it.remove(key) else it[key] = json }
    }

    suspend fun setMapSearchApp(packageName: String?) {
        dataStore.edit { if (packageName == null) it.remove(MAP_SEARCH_APP_KEY) else it[MAP_SEARCH_APP_KEY] = packageName }
    }

    suspend fun setSearchMapsApp(packageName: String?) {
        dataStore.edit { if (packageName == null) it.remove(SEARCH_MAPS_APP_KEY) else it[SEARCH_MAPS_APP_KEY] = packageName }
    }

    /** Which edge the app-overview's own alphabet rail and floating search button sit on - the
     *  App overview page's own setting (see SettingsAppOverviewScreen), not a global one: nothing
     *  else in the launcher has a left/right-dependent layout. */
    val appOverviewHandedness: Flow<Handedness> = dataStore.data.map { prefs ->
        prefs[APP_OVERVIEW_HANDEDNESS_KEY]?.let { runCatching { Handedness.valueOf(it) }.getOrNull() } ?: Handedness.RIGHT
    }

    val appListHeaderLetterAppearance: Flow<ElementAppearance> =
        lookOrBase("search_header_letter", ElementAppearance(fillMode = ElementFillMode.NONE, borderEnabled = true))

    // ---- App overview ----

    val appListShowSearchButton: Flow<Boolean> = dataStore.data.map { it[APP_LIST_SHOW_SEARCH_BUTTON_KEY] ?: true }

    // ---- Page backgrounds ----

    fun pageBackgroundOverride(pageId: Long): Flow<BackgroundConfig?> = backgroundOverrideFor(pageKey(pageId))

    /** A page's own darken/lighten applied to the *global* background while it has no override of its
     *  own; null = the global background's own shade. Kept apart from the override so switching back
     *  to "use global" doesn't lose it. */
    fun pageGlobalShade(pageId: Long): Flow<Float?> = globalShadeFor(pageKey(pageId))

    suspend fun setPageGlobalShade(pageId: Long, shade: Float) = setGlobalShadeFor(pageKey(pageId), shade)

    suspend fun clearPageGlobalShade(pageId: Long) {
        dataStore.edit { it.remove(globalShadeKey(pageKey(pageId))) }
    }

    /** The search function screen's own backdrop, same override/global-shade pair as a page's. */
    val searchBackgroundOverride: Flow<BackgroundConfig?> = backgroundOverrideFor(SEARCH_BACKGROUND_KEY)

    val searchGlobalShade: Flow<Float?> = globalShadeFor(SEARCH_BACKGROUND_KEY)

    suspend fun setSearchBackgroundConfig(config: BackgroundConfig) = setBackgroundConfigFor(SEARCH_BACKGROUND_KEY, config)

    suspend fun clearSearchBackgroundConfig() = clearBackgroundConfigFor(SEARCH_BACKGROUND_KEY)

    suspend fun setSearchGlobalShade(shade: Float) = setGlobalShadeFor(SEARCH_BACKGROUND_KEY, shade)

    private fun globalShadeKey(key: String) = floatPreferencesKey("bg_${key}_global_shade")

    private fun globalShadeFor(key: String): Flow<Float?> = dataStore.data.map { it[globalShadeKey(key)] }

    private suspend fun setGlobalShadeFor(key: String, shade: Float) {
        dataStore.edit { it[globalShadeKey(key)] = shade.coerceIn(-1f, 1f) }
    }

    private fun readBackgroundConfig(prefs: Preferences, key: String, default: BackgroundConfig): BackgroundConfig = BackgroundConfig(
        source = prefs[backgroundSourceKey(key)]?.let { runCatching { BackgroundSource.valueOf(it) }.getOrNull() }
            ?: default.source,
        fill = ColorFill(
            mode = prefs[backgroundFillModeKey(key)]?.let { runCatching { FillMode.valueOf(it) }.getOrNull() }
                ?: default.fill.mode,
            color = prefs[backgroundColorKey(key)] ?: default.fill.color,
            secondaryColor = prefs[backgroundSecondaryColorKey(key)] ?: default.fill.secondaryColor,
            direction = prefs[backgroundDirectionKey(key)]?.let { runCatching { GradientDirection.valueOf(it) }.getOrNull() }
                ?: default.fill.direction
        ),
        imagePath = prefs[backgroundImagePathKey(key)]?.let { com.bisc.flauncher.util.BackgroundImageStore.resolve(context, it) },
        shade = (prefs[backgroundShadeKey(key)] ?: default.shade).coerceIn(-1f, 1f),
        otherShade = (prefs[floatPreferencesKey("bg_${key}_other_shade")] ?: 0f).coerceIn(-1f, 1f),
        panorama = prefs[booleanPreferencesKey("bg_${key}_panorama")] ?: false,
        panoramaCenter = (prefs[floatPreferencesKey("bg_${key}_panorama_center")] ?: 0.5f).coerceIn(0f, 1f)
    )

    private fun backgroundConfigFor(key: String, default: BackgroundConfig): Flow<BackgroundConfig> = dataStore.data.map { prefs ->
        readBackgroundConfig(prefs, key, default)
    }

    // Null exactly when this surface has never been given its own explicit background - the surface
    // then falls back to the single global background instead. Same "null means untouched, fall back to
    // the shared default" shape already used for dockSearchButtonAppearance etc., just applied to layer 1.
    private fun backgroundOverrideFor(key: String): Flow<BackgroundConfig?> = dataStore.data.map { prefs ->
        if (prefs[backgroundSourceKey(key)] == null) null else readBackgroundConfig(prefs, key, BackgroundConfig())
    }

    private suspend fun clearBackgroundConfigFor(key: String) {
        dataStore.edit { prefs ->
            prefs.remove(backgroundSourceKey(key))
            prefs.remove(backgroundColorKey(key))
            prefs.remove(backgroundSecondaryColorKey(key))
            prefs.remove(backgroundFillModeKey(key))
            prefs.remove(backgroundDirectionKey(key))
            prefs.remove(backgroundImagePathKey(key))
            prefs.remove(backgroundShadeKey(key))
            prefs.remove(floatPreferencesKey("bg_${key}_other_shade"))
            prefs.remove(booleanPreferencesKey("bg_${key}_panorama"))
            prefs.remove(floatPreferencesKey("bg_${key}_panorama_center"))
        }
    }

    private fun pageKey(pageId: Long) = "page_$pageId"

    // ---- Layer 1: one global background shared by every surface (pages, app overview, search function),
    // with an optional per-surface override (own color or own image) or, without one, a per-surface
    // darken/lighten of the global one. The image-to-image crossfade flicker that once got per-surface
    // images removed is handled at draw time now (see BackgroundCrossfade).

    val globalBackground: Flow<BackgroundConfig> = backgroundConfigFor(GLOBAL_BACKGROUND_KEY, BackgroundConfig())

    suspend fun setGlobalBackground(config: BackgroundConfig) = setBackgroundConfigFor(GLOBAL_BACKGROUND_KEY, config)

    /** One background for every screen: each page and the search function drop their own and show this
     *  one, and the panorama is switched off (its picture stays). */
    suspend fun setBackgroundForAll(config: BackgroundConfig, pageIds: List<Long>) {
        setGlobalBackground(config)
        val keys = pageIds.map(::pageKey) + SEARCH_BACKGROUND_KEY
        keys.forEach { key ->
            clearBackgroundConfigFor(key)
            dataStore.edit { it.remove(globalShadeKey(key)) }
            com.bisc.flauncher.util.BackgroundImageStore.delete(context, key)
        }
        val panorama = panoramaBackground.first()
        if (panorama.panorama) setPanoramaBackground(panorama.copy(panorama = false))
    }

    /** The panorama over the start pages (the swipeable ones); on when its [BackgroundConfig.panorama] is set. */
    val panoramaBackground: Flow<BackgroundConfig> = backgroundConfigFor(PANORAMA_BACKGROUND_KEY, BackgroundConfig(source = BackgroundSource.IMAGE))

    suspend fun setPanoramaBackground(config: BackgroundConfig) = setBackgroundConfigFor(PANORAMA_BACKGROUND_KEY, config.copy(source = BackgroundSource.IMAGE, panoramaSlot = null))

    /** Panorama used to be a switch on the background for all: it moves to its own setting once,
     *  with its own copy of the picture. */
    suspend fun migratePanorama() {
        val global = globalBackground.first()
        if (!global.panorama) return
        val path = global.imagePath?.let { com.bisc.flauncher.util.BackgroundImageStore.copy(context, it, PANORAMA_BACKGROUND_KEY) }
        setPanoramaBackground(global.copy(imagePath = path, panorama = path != null))
        setGlobalBackground(global.copy(panorama = false))
    }

    suspend fun hasGlobalBackground(): Boolean = dataStore.data.map { it[backgroundSourceKey(GLOBAL_BACKGROUND_KEY)] != null }.first()

    // ---- Gestures ----

    fun gestureAction(gesture: HomeGesture): Flow<GestureAction> = dataStore.data.map { prefs ->
        // No more hardcoded per-gesture fallback here - this repository has no page-id knowledge,
        // so the real SWIPE_UP default (pointing at the App overview page) is
        // seeded once, with real ids, by PageContentRepository.ensureSeeded() instead.
        val type = prefs[gestureTypeKey(gesture)]?.let { runCatching { GestureActionType.valueOf(it) }.getOrNull() }
            ?: GestureActionType.NONE
        GestureAction(type, prefs[gesturePayloadKey(gesture)])
    }

    /** One-shot check, not a [Flow] - used only by seeding code to decide whether a default binding
     *  would still be safe to write (i.e. the user hasn't touched this gesture yet). */
    suspend fun isGestureConfigured(gesture: HomeGesture): Boolean =
        dataStore.data.first().contains(gestureTypeKey(gesture))

    // ---- Setters: general ----

    /** Only Light or Dark is stored; "System" (old settings, designs) becomes what the phone shows now. */
    suspend fun setTheme(theme: ThemePreference) {
        val fixed = if (theme == ThemePreference.SYSTEM) (if (theme.isDark(context)) ThemePreference.DARK else ThemePreference.LIGHT) else theme
        dataStore.edit { it[THEME_KEY] = fixed.name }
    }

    /** Turns the old following choices ("Like the phone", "Like the home screen") into Light or Dark,
     *  once, so both color modes stay put until changed by hand. */
    suspend fun pinColorModes() {
        val prefs = dataStore.data.first()
        val launcher = prefs[THEME_KEY]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() } ?: ThemePreference.SYSTEM
        val launcherDark = launcher.isDark(context)
        if (launcher == ThemePreference.SYSTEM) setTheme(if (launcherDark) ThemePreference.DARK else ThemePreference.LIGHT)
        val mode = prefs[SETTINGS_THEME_KEY]?.let { v -> com.bisc.flauncher.ui.theme.SettingsThemeMode.entries.firstOrNull { it.name == v } }
            ?: com.bisc.flauncher.ui.theme.SettingsThemeMode.LAUNCHER
        val settingsDark = when (mode) {
            com.bisc.flauncher.ui.theme.SettingsThemeMode.LAUNCHER -> launcherDark
            com.bisc.flauncher.ui.theme.SettingsThemeMode.SYSTEM -> ThemePreference.SYSTEM.isDark(context)
            else -> return
        }
        setSettingsThemeMode(if (settingsDark) com.bisc.flauncher.ui.theme.SettingsThemeMode.DARK else com.bisc.flauncher.ui.theme.SettingsThemeMode.LIGHT)
    }

    suspend fun setAppOverviewHandedness(handedness: Handedness) {
        dataStore.edit { it[APP_OVERVIEW_HANDEDNESS_KEY] = handedness.name }
    }

    suspend fun setActiveIconPack(packageName: String?) {
        dataStore.edit { prefs ->
            if (packageName == null) prefs.remove(ICON_PACK_KEY) else prefs[ICON_PACK_KEY] = packageName
        }
    }

    suspend fun setFontPreference(font: FontPreference) {
        dataStore.edit { it[FONT_KEY] = font.name }
    }

    /** Themed icons: apps that have a one-color icon show it in the system colors (Android 13+). */
    val themedIcons: Flow<Boolean> = dataStore.data.map { it[THEMED_ICONS_KEY] ?: false }

    suspend fun setThemedIcons(on: Boolean) {
        dataStore.edit { it[THEMED_ICONS_KEY] = on }
    }

    val iconStyle: Flow<IconStyle> = dataStore.data.map { prefs ->
        IconStyle(
            cornerPercent = prefs[ICON_CORNER_KEY] ?: 44,
            fillSmall = prefs[ICON_FILL_SMALL_KEY] ?: false,
            border = prefs[ICON_BORDER_KEY] ?: false,
            // Before: 1 thin, 2 medium, 3 thick, which drew about that many dp.
            borderWidth = prefs[ICON_BORDER_DP_KEY] ?: prefs[ICON_BORDER_WIDTH_KEY]?.toFloat() ?: 1f,
            borderColor = prefs[ICON_BORDER_COLOR_KEY] ?: 0xCCFFFFFF.toInt(),
            effect = prefs[ICON_EFFECT_KEY] ?: false,
            depth = (prefs[ICON_DEPTH_KEY] ?: com.bisc.flauncher.data.model.DEFAULT_EFFECT_DEPTH).coerceIn(0.1f, 1f),
            depthStyle = com.bisc.flauncher.data.model.depthStyleOf(prefs[ICON_DEPTH_STYLE_KEY]),
            monoSymbol = prefs[ICON_MONO_SYMBOL_KEY],
            monoSurface = prefs[ICON_MONO_SURFACE_KEY]
        )
    }

    suspend fun setIconStyle(style: IconStyle) {
        dataStore.edit {
            it[ICON_CORNER_KEY] = style.cornerPercent
            it[ICON_FILL_SMALL_KEY] = style.fillSmall
            it[ICON_BORDER_KEY] = style.border
            it[ICON_BORDER_DP_KEY] = style.borderWidth
            it.remove(ICON_BORDER_WIDTH_KEY)
            it[ICON_BORDER_COLOR_KEY] = style.borderColor
            it[ICON_EFFECT_KEY] = style.effect
            it[ICON_DEPTH_KEY] = style.depth
            it[ICON_DEPTH_STYLE_KEY] = style.depthStyle.name
            style.monoSymbol?.let { c -> it[ICON_MONO_SYMBOL_KEY] = c } ?: it.remove(ICON_MONO_SYMBOL_KEY)
            style.monoSurface?.let { c -> it[ICON_MONO_SURFACE_KEY] = c } ?: it.remove(ICON_MONO_SURFACE_KEY)
        }
    }

    suspend fun setIconShape(shape: IconShape) {
        dataStore.edit { it[ICON_SHAPE_KEY] = shape.name }
    }

    suspend fun setIconSizePercent(percent: Int) {
        dataStore.edit { it[ICON_SIZE_PERCENT_KEY] = percent.coerceIn(0, 200) }
    }

    suspend fun setDefaultCornerRadiusPercent(percent: Int) {
        dataStore.edit { it[DEFAULT_CORNER_RADIUS_PERCENT_KEY] = percent.coerceIn(0, 100) }
    }

    // ---- Status bar ----

    /** The folder that holds the Panel's widgets (built like a folder's), null until the first one. */
    val panelWidgetFolderId: Flow<Long?> = dataStore.data.map { it[PANEL_WIDGET_FOLDER_KEY] }

    suspend fun setPanelWidgetFolderId(id: Long) = dataStore.edit { it[PANEL_WIDGET_FOLDER_KEY] = id }

    /** Pages whose own Dock is off, and pages whose own Panel is off. */
    val pagesWithoutDock: Flow<Set<Long>> = dataStore.data.map { p -> p[PAGES_WITHOUT_DOCK_KEY].orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }
    val pagesWithoutPanel: Flow<Set<Long>> = dataStore.data.map { p -> p[PAGES_WITHOUT_PANEL_KEY].orEmpty().mapNotNull { it.toLongOrNull() }.toSet() }

    suspend fun setPageShowsDock(pageId: Long, shows: Boolean) = dataStore.edit { p ->
        val now = p[PAGES_WITHOUT_DOCK_KEY].orEmpty()
        p[PAGES_WITHOUT_DOCK_KEY] = if (shows) now - pageId.toString() else now + pageId.toString()
    }

    /** Each page's Dockart while its Dock is on; missing = the Dock with its elements. */
    val pageDockStandIns: Flow<Map<Long, com.bisc.flauncher.data.model.DockStandIn>> = dataStore.data.map { p ->
        p[PAGE_DOCK_STAND_INS_KEY].orEmpty().mapNotNull { entry ->
            val (id, name) = entry.split(':').takeIf { it.size == 2 } ?: return@mapNotNull null
            val standIn = com.bisc.flauncher.data.model.DockStandIn.entries.find { it.name == name } ?: return@mapNotNull null
            id.toLongOrNull()?.let { it to standIn }
        }.toMap()
    }

    suspend fun setPageDockStandIn(pageId: Long, standIn: com.bisc.flauncher.data.model.DockStandIn) = dataStore.edit { p ->
        val others = p[PAGE_DOCK_STAND_INS_KEY].orEmpty().filterNot { it.startsWith("$pageId:") }.toSet()
        p[PAGE_DOCK_STAND_INS_KEY] = if (standIn == com.bisc.flauncher.data.model.DockStandIn.DOCK) others else others + "$pageId:${standIn.name}"
    }

    /** Whether the Dock and the Panel were already given to every page (they used to be Home's only). */
    val dockPerPageDone: Flow<Boolean> = dataStore.data.map { it[DOCK_PER_PAGE_DONE_KEY] ?: false }

    suspend fun setDockPerPageDone() = dataStore.edit { it[DOCK_PER_PAGE_DONE_KEY] = true }

    suspend fun setPageShowsPanel(pageId: Long, shows: Boolean) = dataStore.edit { p ->
        val now = p[PAGES_WITHOUT_PANEL_KEY].orEmpty()
        p[PAGES_WITHOUT_PANEL_KEY] = if (shows) now - pageId.toString() else now + pageId.toString()
    }

    fun pageHideStatusBar(pageId: Long): Flow<Boolean> = dataStore.data.map { it[pageHideStatusBarKey(pageId)] ?: false }

    suspend fun setPageHideStatusBar(pageId: Long, hide: Boolean) {
        dataStore.edit { it[pageHideStatusBarKey(pageId)] = hide }
    }

    private fun pageHideStatusBarKey(pageId: Long) = booleanPreferencesKey("page_hide_status_bar_$pageId")

    val folderHideStatusBar: Flow<Boolean> = dataStore.data.map { it[FOLDER_HIDE_STATUS_BAR_KEY] ?: false }

    suspend fun setFolderHideStatusBar(hide: Boolean) {
        dataStore.edit { it[FOLDER_HIDE_STATUS_BAR_KEY] = hide }
    }

    /** Whether opening a folder also hides the floating dock, like it can hide the status bar. Off by default. */
    val folderHideDock: Flow<Boolean> = dataStore.data.map { it[FOLDER_HIDE_DOCK_KEY] ?: false }

    suspend fun setFolderHideDock(hide: Boolean) {
        dataStore.edit { it[FOLDER_HIDE_DOCK_KEY] = hide }
    }

    /** Default for whether folder items show a text label under their icon - used by any folder
     *  that doesn't set its own [com.bisc.flauncher.data.model.Folder.showLabelsOverrideEnabled]. */
    val folderShowLabels: Flow<Boolean> = dataStore.data.map { it[FOLDER_SHOW_LABELS_KEY] ?: false }

    suspend fun setFolderShowLabels(show: Boolean) {
        dataStore.edit { it[FOLDER_SHOW_LABELS_KEY] = show }
    }

    /** One-shot command: hides the status bar on every screen (search, folders, every page - the
     *  Panel is part of the home page now, so its own pageHideStatusBar entry already covers it). */
    suspend fun setStatusBarHiddenEverywhere(pageIds: List<Long>, hidden: Boolean) {
        dataStore.edit { prefs ->
            prefs[SEARCH_HIDE_STATUS_BAR_KEY] = hidden
            prefs[FOLDER_HIDE_STATUS_BAR_KEY] = hidden
            pageIds.forEach { prefs[pageHideStatusBarKey(it)] = hidden }
        }
    }

    // ---- Element appearance (layers 2 and 3) ----

    private fun customElementAppearanceFor(prefix: String, default: ElementAppearance): Flow<ElementAppearance?> =
        dataStore.data.map { prefs ->
            if (prefs[elementFillModeKeyEnum(prefix)] == null) null else readElementAppearance(prefs, prefix, default, null)
        }

    private suspend fun resetElementAppearanceFor(prefix: String) {
        dataStore.edit { prefs ->
            prefs.remove(elementFillModeKeyEnum(prefix))
            prefs.remove(elementFillColorKey(prefix))
            prefs.remove(elementFillSecondaryColorKey(prefix))
            prefs.remove(elementFillModeKey(prefix))
            prefs.remove(elementFillDirectionKey(prefix))
            prefs.remove(elementOpacityKey(prefix))
            prefs.remove(elementBorderKey(prefix))
            prefs.remove(elementBorderColorKey(prefix))
            prefs.remove(elementBorderWidthKey(prefix))
            prefs.remove(elementContentColorKey(prefix))
            prefs.remove(elementEffectKey(prefix))
            prefs.remove(elementDepthKey(prefix))
            prefs.remove(elementGlowColorKey(prefix))
            prefs.remove(elementGlowMotionKey(prefix))
            prefs.remove(elementDepthStyleKey(prefix))
        }
    }

    val appListRailAppearance: Flow<ElementAppearance?> = customElementAppearanceFor(RAIL_PREFIX, ElementAppearance(borderEnabled = true))

    suspend fun setAppListRailAppearance(appearance: ElementAppearance) = setElementAppearanceFor(RAIL_PREFIX, appearance)

    /** The search button, the App list's search field and the search function rail used to look like
     *  the A-Z rail until changed; now each has its own look. Once, they keep what they showed. */
    suspend fun separateRailFollowers() {
        if (dataStore.data.first()[RAIL_FOLLOWERS_SEPARATED_KEY] == true) return
        val rail = appListRailAppearance.first()
        if (rail != null) {
            val button = appListSearchButtonAppearance.first()
            if (button == null) setAppListSearchButtonAppearance(rail)
            if (appListSearchFieldAppearance.first() == null) setAppListSearchFieldAppearance(button ?: rail)
            if (searchRailAppearance.first() == null) setSearchRailAppearance(rail)
        }
        val railCorner = alphabetRailCornerPercent.first()
        if (railCorner != null && searchRailCornerRadiusPercent.first() == null) setSearchRailCornerRadiusPercent(railCorner)
        dataStore.edit { it[RAIL_FOLLOWERS_SEPARATED_KEY] = true }
    }

    suspend fun resetAppListRailAppearance() = resetElementAppearanceFor(RAIL_PREFIX)

    val appListSearchButtonAppearance: Flow<ElementAppearance?> =
        customElementAppearanceFor("app_list_search_button", ElementAppearance(borderEnabled = true))

    suspend fun resetAppListSearchButtonAppearance() = resetElementAppearanceFor("app_list_search_button")

    suspend fun setFolderCardAppearance(appearance: ElementAppearance) = setElementAppearanceFor("folder_card", appearance)

    suspend fun setSearchAppearance(appearance: ElementAppearance) = setElementAppearanceFor("search_appearance", appearance)

    /** A part's own look, else the base look, else its built-in [default]. */
    private fun lookOrBase(prefix: String, default: ElementAppearance): Flow<ElementAppearance> = dataStore.data.map { prefs ->
        when {
            prefs[elementFillModeKeyEnum(prefix)] != null -> readElementAppearance(prefs, prefix, default, null)
            prefs[elementFillModeKeyEnum(BASE_LOOK)] != null -> readElementAppearance(prefs, BASE_LOOK, ElementAppearance(), null)
            else -> default
        }
    }

    private fun elementAppearanceFor(prefix: String, default: ElementAppearance, defaultFillColor: Int? = null): Flow<ElementAppearance> =
        dataStore.data.map { prefs -> readElementAppearance(prefs, prefix, default, defaultFillColor) }

    private fun readElementAppearance(
        prefs: androidx.datastore.preferences.core.Preferences,
        prefix: String,
        default: ElementAppearance,
        defaultFillColor: Int?
    ): ElementAppearance =
        ElementAppearance(
            fillMode = prefs[elementFillModeKeyEnum(prefix)]?.let { runCatching { ElementFillMode.valueOf(it) }.getOrNull() }
                ?: default.fillMode,
            fill = ColorFill(
                mode = prefs[elementFillModeKey(prefix)]?.let { runCatching { FillMode.valueOf(it) }.getOrNull() } ?: default.fill.mode,
                color = prefs[elementFillColorKey(prefix)] ?: defaultFillColor ?: resolveDefaultSurfaceColor(prefs),
                secondaryColor = prefs[elementFillSecondaryColorKey(prefix)] ?: default.fill.secondaryColor,
                direction = prefs[elementFillDirectionKey(prefix)]?.let { runCatching { GradientDirection.valueOf(it) }.getOrNull() }
                    ?: default.fill.direction
            ),
            opacity = (prefs[elementOpacityKey(prefix)] ?: default.opacity).coerceIn(0f, 1f),
            borderEnabled = prefs[elementBorderKey(prefix)] ?: default.borderEnabled,
            borderColor = prefs[elementBorderColorKey(prefix)] ?: default.borderColor,
            borderWidth = (prefs[elementBorderWidthKey(prefix)] ?: default.borderWidth).coerceIn(0.5f, 6f),
            contentColor = prefs[elementContentColorKey(prefix)] ?: default.contentColor,
            effect = prefs[elementEffectKey(prefix)]?.let { runCatching { ElementEffect.valueOf(it) }.getOrNull() } ?: default.effect,
            depth = (prefs[elementDepthKey(prefix)] ?: default.depth).coerceIn(0.1f, 1f),
            depthStyle = prefs[elementDepthStyleKey(prefix)]?.let { com.bisc.flauncher.data.model.depthStyleOf(it) } ?: default.depthStyle,
            glowColor = prefs[elementGlowColorKey(prefix)] ?: default.glowColor,
            glowMotion = prefs[elementGlowMotionKey(prefix)]?.let { v -> com.bisc.flauncher.data.design.EffectMotion.entries.firstOrNull { it.name == v } } ?: default.glowMotion
        )

    private fun resolveDefaultSurfaceColor(prefs: Preferences): Int {
        val theme = prefs[THEME_KEY]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() } ?: ThemePreference.SYSTEM
        return defaultBoxFillColorFor(theme.isDark(context))
    }

    private suspend fun setElementAppearanceFor(prefix: String, appearance: ElementAppearance) {
        dataStore.edit { prefs ->
            prefs[elementFillModeKeyEnum(prefix)] = appearance.fillMode.name
            prefs[elementFillColorKey(prefix)] = appearance.fill.color
            prefs[elementFillSecondaryColorKey(prefix)] = appearance.fill.secondaryColor
            prefs[elementFillModeKey(prefix)] = appearance.fill.mode.name
            prefs[elementFillDirectionKey(prefix)] = appearance.fill.direction.name
            prefs[elementOpacityKey(prefix)] = appearance.opacity.coerceIn(0f, 1f)
            prefs[elementBorderKey(prefix)] = appearance.borderEnabled
            appearance.borderColor?.let { prefs[elementBorderColorKey(prefix)] = it } ?: prefs.remove(elementBorderColorKey(prefix))
            prefs[elementBorderWidthKey(prefix)] = appearance.borderWidth.coerceIn(0.5f, 6f)
            appearance.contentColor?.let { prefs[elementContentColorKey(prefix)] = it } ?: prefs.remove(elementContentColorKey(prefix))
            prefs[elementEffectKey(prefix)] = appearance.effect.name
            prefs[elementDepthKey(prefix)] = appearance.depth.coerceIn(0.1f, 1f)
            prefs[elementDepthStyleKey(prefix)] = appearance.depthStyle.name
            appearance.glowColor?.let { prefs[elementGlowColorKey(prefix)] = it } ?: prefs.remove(elementGlowColorKey(prefix))
            appearance.glowMotion?.let { prefs[elementGlowMotionKey(prefix)] = it.name } ?: prefs.remove(elementGlowMotionKey(prefix))
        }
    }

    private fun elementFillModeKeyEnum(prefix: String) = stringPreferencesKey("${prefix}_style")
    /** Drops the pictures parts were once filled with (that fill is gone). */
    suspend fun dropPartPictureKeys() {
        dataStore.edit { prefs ->
            prefs.asMap().keys.filter { it.name.endsWith("_image") || it.name.endsWith("_image_luminance") || it.name.endsWith("_image_shade") }
                .forEach { prefs.remove(it) }
        }
    }
    private fun elementFillColorKey(prefix: String) = intPreferencesKey("${prefix}_fill_color")
    private fun elementFillSecondaryColorKey(prefix: String) = intPreferencesKey("${prefix}_fill_color2")
    private fun elementFillModeKey(prefix: String) = stringPreferencesKey("${prefix}_fill_mode")
    private fun elementFillDirectionKey(prefix: String) = stringPreferencesKey("${prefix}_fill_direction")
    private fun elementOpacityKey(prefix: String) = floatPreferencesKey("${prefix}_opacity")
    private fun elementBorderKey(prefix: String) = booleanPreferencesKey("${prefix}_border")
    private fun elementBorderColorKey(prefix: String) = intPreferencesKey("${prefix}_border_color")
    private fun elementBorderWidthKey(prefix: String) = floatPreferencesKey("${prefix}_border_width")
    private fun elementContentColorKey(prefix: String) = intPreferencesKey("${prefix}_content_color")
    private fun elementEffectKey(prefix: String) = stringPreferencesKey("${prefix}_effect")
    private fun elementDepthKey(prefix: String) = floatPreferencesKey("${prefix}_depth")
    private fun elementGlowColorKey(prefix: String) = intPreferencesKey("${prefix}_glow_color")
    private fun elementGlowMotionKey(prefix: String) = stringPreferencesKey("${prefix}_glow_motion")
    private fun elementDepthStyleKey(prefix: String) = stringPreferencesKey("${prefix}_depth_style")

    // ---- Setters: display and search function ----

    suspend fun setAccentColor(argb: Int) {
        dataStore.edit { it[ACCENT_COLOR_KEY] = argb }
    }


    suspend fun setChargingAnimationEnabled(enabled: Boolean) {
        dataStore.edit { it[CHARGING_ANIMATION_ENABLED_KEY] = enabled }
    }

    suspend fun setAppListShowAzIndex(show: Boolean) {
        dataStore.edit { it[SEARCH_SHOW_AZ_INDEX_KEY] = show }
    }

    suspend fun setSearchHideStatusBar(hide: Boolean) {
        dataStore.edit { it[SEARCH_HIDE_STATUS_BAR_KEY] = hide }
    }

    suspend fun setAppListHeaderLetterAppearance(appearance: ElementAppearance) = setElementAppearanceFor("search_header_letter", appearance)


    suspend fun setAppListSearchButtonAppearance(appearance: ElementAppearance) =
        setElementAppearanceFor("app_list_search_button", appearance)


    // ---- App grid page ----

    val appGridColumns: Flow<Int> = dataStore.data.map { (it[APP_GRID_COLUMNS_KEY] ?: 4).coerceIn(3, 6) }

    /** Pages side by side to swipe through, instead of one long list scrolled up and down. */
    val appGridHorizontal: Flow<Boolean> = dataStore.data.map { it[APP_GRID_HORIZONTAL_KEY] ?: false }

    suspend fun setAppGridHorizontal(horizontal: Boolean) {
        dataStore.edit { it[APP_GRID_HORIZONTAL_KEY] = horizontal }
    }

    /** Rows per page when swiping sideways; 0 = as many as fit. */
    val appGridRows: Flow<Int> = dataStore.data.map { (it[APP_GRID_ROWS_KEY] ?: 0).let { r -> if (r == 0) 0 else r.coerceIn(3, 8) } }

    suspend fun setAppGridRows(rows: Int) {
        dataStore.edit { it[APP_GRID_ROWS_KEY] = if (rows <= 0) 0 else rows.coerceIn(3, 8) }
    }

    val appGridPageDots: Flow<Boolean> = dataStore.data.map { it[APP_GRID_PAGE_DOTS_KEY] ?: true }

    suspend fun setAppGridPageDots(show: Boolean) {
        dataStore.edit { it[APP_GRID_PAGE_DOTS_KEY] = show }
    }

    suspend fun setAppGridColumns(columns: Int) {
        dataStore.edit { it[APP_GRID_COLUMNS_KEY] = columns.coerceIn(3, 6) }
    }

    /** Icon size on top of the global one, in percent. */
    val appGridIconSizePercent: Flow<Int> = dataStore.data.map { (it[APP_GRID_ICON_SIZE_KEY] ?: 100).coerceIn(60, 140) }

    suspend fun setAppGridIconSizePercent(percent: Int) {
        dataStore.edit { it[APP_GRID_ICON_SIZE_KEY] = percent.coerceIn(60, 140) }
    }

    val appGridShowLabels: Flow<Boolean> = dataStore.data.map { it[APP_GRID_SHOW_LABELS_KEY] ?: true }

    suspend fun setAppGridShowLabels(show: Boolean) {
        dataStore.edit { it[APP_GRID_SHOW_LABELS_KEY] = show }
    }

    val appGridBarPosition: Flow<AppGridBarPosition> = dataStore.data.map { prefs ->
        prefs[APP_GRID_BAR_POSITION_KEY]?.let { runCatching { AppGridBarPosition.valueOf(it) }.getOrNull() } ?: AppGridBarPosition.BOTTOM
    }

    suspend fun setAppGridBarPosition(position: AppGridBarPosition) {
        dataStore.edit { it[APP_GRID_BAR_POSITION_KEY] = position.name }
    }

    /** Tapping the grid's search field opens search function instead of filtering the grid. */


    val appGridBarAppearance: Flow<ElementAppearance?> =
        customElementAppearanceFor("app_grid_search_bar", ElementAppearance(borderEnabled = true))

    suspend fun setAppGridBarAppearance(appearance: ElementAppearance) = setElementAppearanceFor("app_grid_search_bar", appearance)

    suspend fun resetAppGridBarAppearance() = resetElementAppearanceFor("app_grid_search_bar")

    /** The folders shown on the App grid page, in this order. */
    val appGridFolderIds: Flow<List<Long>> = dataStore.data.map { prefs ->
        prefs[APP_GRID_FOLDERS_KEY].orEmpty().split(',').mapNotNull { it.toLongOrNull() }
    }

    suspend fun setAppGridFolderIds(ids: List<Long>) {
        dataStore.edit { it[APP_GRID_FOLDERS_KEY] = ids.joinToString(",") }
    }

    /** Folders sorted in among the apps by name, instead of together at the top. */
    val appGridFoldersAlphabetical: Flow<Boolean> = dataStore.data.map { it[APP_GRID_FOLDERS_ALPHABETICAL_KEY] ?: false }

    suspend fun setAppGridFoldersAlphabetical(alphabetical: Boolean) {
        dataStore.edit { it[APP_GRID_FOLDERS_ALPHABETICAL_KEY] = alphabetical }
    }

    /** Apps inside a shown folder are left out of the grid itself. */
    val appGridHideFolderApps: Flow<Boolean> = dataStore.data.map { it[APP_GRID_HIDE_FOLDER_APPS_KEY] ?: false }

    suspend fun setAppGridHideFolderApps(hide: Boolean) {
        dataStore.edit { it[APP_GRID_HIDE_FOLDER_APPS_KEY] = hide }
    }

    suspend fun setAppListShowSearchButton(show: Boolean) {
        dataStore.edit { it[APP_LIST_SHOW_SEARCH_BUTTON_KEY] = show }
    }

    // ---- Setters: backgrounds, gestures ----

    suspend fun setPageBackgroundConfig(pageId: Long, config: BackgroundConfig) =
        setBackgroundConfigFor(pageKey(pageId), config)

    suspend fun clearPageBackgroundConfig(pageId: Long) = clearBackgroundConfigFor(pageKey(pageId))

    private suspend fun setBackgroundConfigFor(key: String, config: BackgroundConfig) {
        dataStore.edit { prefs ->
            prefs[backgroundSourceKey(key)] = config.source.name
            prefs[backgroundColorKey(key)] = config.fill.color
            prefs[backgroundSecondaryColorKey(key)] = config.fill.secondaryColor
            prefs[backgroundFillModeKey(key)] = config.fill.mode.name
            prefs[backgroundDirectionKey(key)] = config.fill.direction.name
            if (config.imagePath != null) prefs[backgroundImagePathKey(key)] = config.imagePath
            else prefs.remove(backgroundImagePathKey(key))
            prefs[backgroundShadeKey(key)] = config.shade.coerceIn(-1f, 1f)
            prefs[floatPreferencesKey("bg_${key}_other_shade")] = config.otherShade.coerceIn(-1f, 1f)
            prefs[booleanPreferencesKey("bg_${key}_panorama")] = config.panorama
            prefs[floatPreferencesKey("bg_${key}_panorama_center")] = config.panoramaCenter.coerceIn(0f, 1f)
        }
    }

    private fun backgroundSourceKey(key: String) = stringPreferencesKey("bg_${key}_source")
    private fun backgroundColorKey(key: String) = intPreferencesKey("bg_${key}_color")
    private fun backgroundSecondaryColorKey(key: String) = intPreferencesKey("bg_${key}_color2")
    private fun backgroundFillModeKey(key: String) = stringPreferencesKey("bg_${key}_fill_mode")
    private fun backgroundDirectionKey(key: String) = stringPreferencesKey("bg_${key}_direction")
    private fun backgroundImagePathKey(key: String) = stringPreferencesKey("bg_${key}_image_path")
    private fun backgroundShadeKey(key: String) = floatPreferencesKey("bg_${key}_shade")

    /** The look a fresh install starts with: light or dark like the phone, rounded font, tips on, and
     *  the search, app list and folder appearance the launcher was designed with. Only written on
     *  first start. */
    suspend fun applyFreshInstallDefaults() {
        dataStore.edit {
            it[booleanPreferencesKey("app_list_own_search")] = false
            it[booleanPreferencesKey("app_list_search_button_border")] = true
            it[intPreferencesKey("app_list_search_button_border_color")] = -15901451
            it[floatPreferencesKey("app_list_search_button_border_width")] = 1.0f
            it[intPreferencesKey("app_list_search_button_fill_color")] = -986896
            it[intPreferencesKey("app_list_search_button_fill_color2")] = -16777216
            it[stringPreferencesKey("app_list_search_button_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("app_list_search_button_fill_mode")] = "SOLID"
            it[floatPreferencesKey("app_list_search_button_opacity")] = 1.0f
            it[stringPreferencesKey("app_list_search_button_style")] = "COLOR"
            it[booleanPreferencesKey("app_list_show_search_button")] = true
            it[booleanPreferencesKey("carousel_endless")] = false
            it[booleanPreferencesKey("folder_card_border")] = true
            it[floatPreferencesKey("folder_card_border_width")] = 1.0f
            it[intPreferencesKey("folder_card_fill_color")] = -1
            it[intPreferencesKey("folder_card_fill_color2")] = -16777216
            it[stringPreferencesKey("folder_card_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("folder_card_fill_mode")] = "SOLID"
            it[floatPreferencesKey("folder_card_opacity")] = 0.8f
            it[stringPreferencesKey("folder_card_style")] = "COLOR"
            it[booleanPreferencesKey("folder_hide_dock")] = true
            it[booleanPreferencesKey("folder_hide_status_bar")] = true
            it[booleanPreferencesKey("folder_show_labels")] = false
            it[stringPreferencesKey("font_preference")] = "ROUNDED"
            it[booleanPreferencesKey("music_cover_rounded")] = true
            it[booleanPreferencesKey("search_alphabet_rail_border")] = true
            it[intPreferencesKey("search_alphabet_rail_border_color")] = -15901451
            it[floatPreferencesKey("search_alphabet_rail_border_width")] = 1.0f
            it[intPreferencesKey("search_alphabet_rail_fill_color")] = -986896
            it[intPreferencesKey("search_alphabet_rail_fill_color2")] = -16777216
            it[stringPreferencesKey("search_alphabet_rail_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("search_alphabet_rail_fill_mode")] = "SOLID"
            it[floatPreferencesKey("search_alphabet_rail_opacity")] = 1.0f
            it[stringPreferencesKey("search_alphabet_rail_style")] = "COLOR"
            it[booleanPreferencesKey("search_appearance_border")] = true
            it[floatPreferencesKey("search_appearance_border_width")] = 1.0f
            it[intPreferencesKey("search_appearance_fill_color")] = -1
            it[intPreferencesKey("search_appearance_fill_color2")] = -16777216
            it[stringPreferencesKey("search_appearance_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("search_appearance_fill_mode")] = "SOLID"
            it[floatPreferencesKey("search_appearance_opacity")] = 1.0f
            it[stringPreferencesKey("search_appearance_style")] = "COLOR"
            it[booleanPreferencesKey("search_bar_border")] = false
            it[intPreferencesKey("search_bar_border_color")] = -15901450
            it[floatPreferencesKey("search_bar_border_width")] = 1.0f
            it[intPreferencesKey("search_bar_fill_color")] = -394759
            it[intPreferencesKey("search_bar_fill_color2")] = -16777216
            it[stringPreferencesKey("search_bar_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("search_bar_fill_mode")] = "SOLID"
            it[floatPreferencesKey("search_bar_opacity")] = 1.0f
            it[stringPreferencesKey("search_bar_style")] = "COLOR"
            it[stringPreferencesKey("search_category_order")] = "APPS,FOLDERS,CONTACTS,SETTINGS,LAUNCHER_SETTINGS,WEBSITES,PLACES,SHORTCUTS,WEB,AI"
            it[booleanPreferencesKey("search_header_letter_border")] = true
            it[intPreferencesKey("search_header_letter_border_color")] = -15901451
            it[floatPreferencesKey("search_header_letter_border_width")] = 1.0f
            it[intPreferencesKey("search_header_letter_content_color")] = -15901451
            it[intPreferencesKey("search_header_letter_fill_color")] = -986896
            it[intPreferencesKey("search_header_letter_fill_color2")] = -16777216
            it[stringPreferencesKey("search_header_letter_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("search_header_letter_fill_mode")] = "SOLID"
            it[floatPreferencesKey("search_header_letter_opacity")] = 1.0f
            it[stringPreferencesKey("search_header_letter_style")] = "COLOR"
            it[booleanPreferencesKey("search_hide_status_bar")] = true
            it[booleanPreferencesKey("search_include_launcher_settings")] = false
            it[booleanPreferencesKey("search_include_settings")] = false
            it[booleanPreferencesKey("search_include_shortcuts")] = false
            it[booleanPreferencesKey("search_keyboard_cap_arrow")] = true
            it[intPreferencesKey("search_keyboard_cap_color")] = -394759
            it[booleanPreferencesKey("search_keyboard_cap_enabled")] = true
            it[booleanPreferencesKey("search_results_border")] = false
            it[floatPreferencesKey("search_results_border_width")] = 1.0f
            it[intPreferencesKey("search_results_fill_color")] = -394759
            it[intPreferencesKey("search_results_fill_color2")] = -16777216
            it[stringPreferencesKey("search_results_fill_direction")] = "TOP_TO_BOTTOM"
            it[stringPreferencesKey("search_results_fill_mode")] = "SOLID"
            it[floatPreferencesKey("search_results_opacity")] = 1.0f
            it[stringPreferencesKey("search_results_style")] = "COLOR"
            it[booleanPreferencesKey("search_show_az_index")] = true
            it[booleanPreferencesKey("show_settings_tips")] = true
            it[stringPreferencesKey("theme")] = "SYSTEM"
            it[WELCOME_PENDING_KEY] = true
        }
    }

    /** Whether the welcome walkthrough is still to be shown (fresh installs only). */
    val welcomePending: Flow<Boolean> = dataStore.data.map { it[WELCOME_PENDING_KEY] ?: false }

    suspend fun clearWelcomePending() {
        dataStore.edit { it[WELCOME_PENDING_KEY] = false }
    }


    suspend fun setGestureAction(gesture: HomeGesture, action: GestureAction) {
        dataStore.edit { prefs ->
            prefs[gestureTypeKey(gesture)] = action.type.name
            if (action.payload != null) prefs[gesturePayloadKey(gesture)] = action.payload
            else prefs.remove(gesturePayloadKey(gesture))
        }
    }

    private fun gestureTypeKey(gesture: HomeGesture) = stringPreferencesKey("gesture_${gesture.name}_type")
    private fun gesturePayloadKey(gesture: HomeGesture) = stringPreferencesKey("gesture_${gesture.name}_payload")

    companion object {
        private const val GLOBAL_BACKGROUND_KEY = "global"
        const val PANORAMA_BACKGROUND_KEY = "panorama"
        const val SEARCH_BACKGROUND_KEY = "search_page"
        private val WELCOME_PENDING_KEY = booleanPreferencesKey("welcome_pending")
        private val DEFAULT_ACCENT_COLOR = com.bisc.flauncher.ui.theme.DEFAULT_ACCENT_COLOR

        private val THEME_KEY = stringPreferencesKey("theme")
        private val APP_OVERVIEW_HANDEDNESS_KEY = stringPreferencesKey("app_overview_handedness")
        private val ICON_PACK_KEY = stringPreferencesKey("active_icon_pack")
        private val FONT_KEY = stringPreferencesKey("font_preference")
        private val ICON_SHAPE_KEY = stringPreferencesKey("icon_shape")
        private val ICON_CORNER_KEY = intPreferencesKey("icon_corner_percent")
        private val ICON_FILL_SMALL_KEY = booleanPreferencesKey("icon_fill_small")
        private val ICON_BORDER_KEY = booleanPreferencesKey("icon_border")
        private val ICON_BORDER_WIDTH_KEY = intPreferencesKey("icon_border_width")
        private val ICON_BORDER_DP_KEY = floatPreferencesKey("icon_border_dp")
        private val ICON_EFFECT_KEY = booleanPreferencesKey("icon_effect")
        private val ICON_DEPTH_KEY = floatPreferencesKey("icon_depth")
        private val ICON_DEPTH_STYLE_KEY = stringPreferencesKey("icon_depth_style")
        private val ICON_MONO_SYMBOL_KEY = intPreferencesKey("icon_mono_symbol")
        private val ICON_MONO_SURFACE_KEY = intPreferencesKey("icon_mono_surface")
        private val ICON_BORDER_COLOR_KEY = intPreferencesKey("icon_border_color")
        private val THEMED_ICONS_KEY = booleanPreferencesKey("themed_icons")
        // Renamed from the old "icon_size_percent" key when the scale changed from a -50..50
        // offset to a direct 0..200 percent, so a pre-existing stored offset is never misread as
        // the new absolute percent - it just reads back as unset (100, the new default) instead.
        private val ICON_SIZE_PERCENT_KEY = intPreferencesKey("icon_size_scale_percent")
        private val DEFAULT_CORNER_RADIUS_PERCENT_KEY = intPreferencesKey("default_corner_radius_percent")
        private val FOLDER_HIDE_STATUS_BAR_KEY = booleanPreferencesKey("folder_hide_status_bar")
        private val FOLDER_HIDE_DOCK_KEY = booleanPreferencesKey("folder_hide_dock")
        private val FOLDER_SHOW_LABELS_KEY = booleanPreferencesKey("folder_show_labels")
        private val ACCENT_COLOR_KEY = intPreferencesKey("accent_color")
        private val CHARGING_ANIMATION_COLOR_KEY = intPreferencesKey("charging_animation_color")
        private val CHARGING_ANIMATION_ENABLED_KEY = booleanPreferencesKey("charging_animation_enabled")
        private val SEARCH_SHOW_AZ_INDEX_KEY = booleanPreferencesKey("search_show_az_index")
        private val SEARCH_HIDE_STATUS_BAR_KEY = booleanPreferencesKey("search_hide_status_bar")
        private val SEARCH_ENGINE_KEY = stringPreferencesKey("search_engine")
        private val SEARCH_ENGINE_CUSTOM_URL_KEY = stringPreferencesKey("search_engine_custom_url")
        private val SEARCH_CATEGORY_ORDER_KEY = stringPreferencesKey("search_category_order")
        private val SEARCH_REMOVED_KEY = stringPreferencesKey("search_removed_categories")
        private val SEARCH_AI_APP_KEY = stringPreferencesKey("search_ai_app")
        private val SEARCH_AI_APPS_KEY = stringPreferencesKey("search_ai_apps")
        private val SEARCH_RAIL_HIDDEN_KEY = stringPreferencesKey("search_rail_hidden")
        private val RAIL_FOLLOWERS_SEPARATED_KEY = booleanPreferencesKey("rail_followers_separated")
        private val FOLDER_CORNER_KEY = intPreferencesKey("folder_corner_percent")
        private val SEARCH_KEYBOARD_OVERLAP_KEY = intPreferencesKey("search_keyboard_overlap_px")
        private const val NEW_BOX_LOOK = "design_new_box"
        private const val NEW_WIDGET_LOOK = "design_new_widget"
        private val NEW_BOX_CORNER_KEY = intPreferencesKey("design_new_box_corner")
        private val NEW_WIDGET_CORNER_KEY = intPreferencesKey("design_new_widget_corner")
        private val CORNER_SCALE_KEY = booleanPreferencesKey("corners_one_scale")
        private val SEARCH_ENGINES_KEY = stringPreferencesKey("search_engines")
        private val SEARCH_BROWSER_APP_KEY = stringPreferencesKey("search_browser_app")
        private val SEARCH_MAPS_APP_KEY = stringPreferencesKey("search_maps_app")
        private val WEB_SEARCH_BROWSER_APP_KEY = stringPreferencesKey("web_search_browser_app")
        private val MAP_SEARCH_APP_KEY = stringPreferencesKey("map_search_app")
        private fun searchIncludeKey(storageKey: String) = booleanPreferencesKey("search_include_$storageKey")
        // A new key: the keyboard opens by itself for everyone again, once, since search needs it.
        private val SEARCH_KEYBOARD_OPEN_KEY = booleanPreferencesKey("search_keyboard_open")
        private val SEARCH_CATEGORY_RAIL_LEFT_KEY = booleanPreferencesKey("search_category_rail_left")
        private val SEARCH_FAVORITES_KEY = stringPreferencesKey("search_favorites")
        private val SEARCH_FAVORITES_MODE_KEY = stringPreferencesKey("search_favorites_mode")
        private val APP_LAUNCH_COUNTS_KEY = stringPreferencesKey("app_launch_counts")
        private val APP_LAST_LAUNCH_KEY = stringPreferencesKey("app_last_launch")
        private val CATEGORIES_BAR_KEY = stringPreferencesKey("categories_bar")
        private val CATEGORIES_BAR_LEFT_KEY = booleanPreferencesKey("categories_bar_left")
        private val CATEGORIES_SIDE_LIST_KEY = booleanPreferencesKey("categories_side_list")
        private val CATEGORY_WIDGETS_KEY = stringPreferencesKey("category_widgets")
        private val CATEGORY_PALETTE_KEY = stringPreferencesKey("category_palette")
        private val CATEGORIES_SHOW_SEARCH_KEY = booleanPreferencesKey("categories_show_search")
        private const val CATEGORIES_FIELD_LOOK = "categories_field"
        private const val CATEGORIES_CHIP_LOOK = "categories_chip"
        private const val CATEGORIES_CARD_LOOK = "categories_card"
        private val CATEGORIES_FIELD_CORNER_KEY = intPreferencesKey("categories_field_corner")
        private val CATEGORIES_CHIP_CORNER_KEY = intPreferencesKey("categories_chip_corner")
        private val CATEGORIES_CARD_CORNER_KEY = intPreferencesKey("categories_card_corner")
        private val CATEGORIES_LABELS_KEY = booleanPreferencesKey("categories_labels")
        private val CATEGORIES_BAR_LABELS_KEY = booleanPreferencesKey("categories_bar_labels")
        private val CATEGORIES_BAR_BACK_KEY = booleanPreferencesKey("categories_bar_back")
        private val BASE_BORDER_COLOR_KEY = intPreferencesKey("base_border_color")
        private const val BASE_LOOK = "base_look"
        private val BASE_CONTENT_COLOR_KEY = intPreferencesKey("base_content_color")
        private val LAUNCH_TRACKING_SINCE_KEY = longPreferencesKey("launch_tracking_since")
        private val LOCK_PORTRAIT_KEY = booleanPreferencesKey("lock_portrait")
        private val SETTINGS_THEME_KEY = stringPreferencesKey("settings_theme")
        private val ACTIVE_WALLPAPER_PACK_KEY = stringPreferencesKey("active_wallpaper_pack")
        private val APP_LIST_SEARCH_BUTTON_CORNER_KEY = intPreferencesKey("app_list_search_button_corner_percent")
        private val ALPHABET_RAIL_CORNER_KEY = intPreferencesKey("alphabet_rail_corner_percent")
        private val APP_LIST_FIELD_CORNER_KEY = intPreferencesKey("app_list_field_corner_percent")
        private val MENU_CORNER_KEY = intPreferencesKey("menu_corner_percent")
        private val PAGES_WITHOUT_DOCK_KEY = stringSetPreferencesKey("pages_without_dock")
        private val PAGE_DOCK_STAND_INS_KEY = stringSetPreferencesKey("page_dock_stand_ins")
        private val PANEL_WIDGET_FOLDER_KEY = androidx.datastore.preferences.core.longPreferencesKey("panel_widget_folder_id")
        private val DOCK_PER_PAGE_DONE_KEY = androidx.datastore.preferences.core.booleanPreferencesKey("dock_per_page_done")
        private val PAGES_WITHOUT_PANEL_KEY = stringSetPreferencesKey("pages_without_panel")
        private val APP_GRID_FIELD_CORNER_KEY = intPreferencesKey("app_grid_field_corner_percent")
        private val DESIGN_EFFECTS_KEY = stringPreferencesKey("design_effects")
        private val DESIGN_PAGE_COLOR_KEY = intPreferencesKey("design_page_color")
        private val ACTIVE_DESIGN_KEY = stringPreferencesKey("active_design")
        private val ACTIVE_DESIGN_PARTS_KEY = androidx.datastore.preferences.core.stringSetPreferencesKey("active_design_parts")
        private val MOTION_LEVEL_KEY = stringPreferencesKey("motion_level")
        private val WIDGET_PAGING_MODE_KEY = stringPreferencesKey("widget_paging_mode")
        private val WIDGET_ARROW_STYLE_KEY = stringPreferencesKey("widget_arrow_style")
        private val WIDGET_ARROW_ALPHA_KEY = intPreferencesKey("widget_arrow_alpha")
        private val WIDGET_ARROW_CORNER_KEY = intPreferencesKey("widget_arrow_corner")
        private const val WIDGET_ARROW_PREFIX = "widget_arrow"
        private val SHOW_SETTINGS_TIPS_KEY = booleanPreferencesKey("show_settings_tips")
        private val ACCESSIBILITY_MODE_KEY = booleanPreferencesKey("accessibility_mode")
        private val SETTINGS_LOCKED_KEY = booleanPreferencesKey("settings_locked")
        private val SEARCH_KEYBOARD_NO_LEARNING_KEY = booleanPreferencesKey("search_keyboard_no_learning")
        private val SHOW_NOTIFICATION_DOTS_KEY = booleanPreferencesKey("show_notification_dots")
        private val NOTIFICATION_DOT_COUNT_KEY = booleanPreferencesKey("notification_dot_count")
        private val NOTIFICATION_DOT_COLOR_KEY = intPreferencesKey("notification_dot_color")
        private val CAROUSEL_ENDLESS_KEY = booleanPreferencesKey("carousel_endless")
        private val CAROUSEL_ENDLESS_VERTICAL_KEY = booleanPreferencesKey("carousel_endless_vertical")
        private val SWIPE_ZONES_KEY = stringPreferencesKey("swipe_zones")
        private val PAGE_GESTURES_KEY = stringPreferencesKey("page_gestures")
        private val MUSIC_SOURCES_KEY = stringSetPreferencesKey("music_sources")
        private val MUSIC_COVER_ROUNDED_KEY = booleanPreferencesKey("music_cover_rounded")
        private const val SEARCH_BAR_PREFIX = "search_bar"
        private val SEARCH_BAR_CORNER_RADIUS_KEY = intPreferencesKey("search_bar_corner_radius_percent")
        private val SEARCH_FIELD_CORNER_RADIUS_KEY = intPreferencesKey("search_field_corner_radius_percent")
        private val SEARCH_RAIL_CORNER_RADIUS_KEY = intPreferencesKey("search_category_rail_corner_radius_percent")
        const val SEARCH_RAIL_PREFIX = "search_category_rail"
        private const val SEARCH_RESULTS_PREFIX = "search_results"
        private val SEARCH_RESULTS_CORNER_RADIUS_KEY = intPreferencesKey("search_results_corner_radius_percent")
        private val SEARCH_RESULTS_EDGE_TO_EDGE_KEY = booleanPreferencesKey("search_results_edge_to_edge")
        private val SEARCH_RESULTS_SECTIONS_KEY = booleanPreferencesKey("search_results_sections")
        private val SEARCH_APPS_AS_LIST_KEY = booleanPreferencesKey("search_apps_list")
        private val SEARCH_BAR_AT_BOTTOM_KEY = booleanPreferencesKey("search_bar_at_bottom")
        private val SEARCH_BAR_SHOW_CATEGORIES_KEY = booleanPreferencesKey("search_bar_show_categories")
        private val SEARCH_KEYBOARD_CAP_ENABLED_KEY = booleanPreferencesKey("search_keyboard_cap_enabled")
        private val SEARCH_KEYBOARD_CAP_COLOR_KEY = intPreferencesKey("search_keyboard_cap_color")
        private val SEARCH_KEYBOARD_CAP_CORNER_RADIUS_KEY = intPreferencesKey("search_keyboard_cap_corner_radius_percent")
        private val SEARCH_KEYBOARD_CAP_ARROW_KEY = booleanPreferencesKey("search_keyboard_cap_arrow")
        const val DEFAULT_KEYBOARD_CAP_COLOR = 0xFFECEEF4.toInt()
        private const val RAIL_PREFIX = "search_alphabet_rail"
        private val APP_LIST_SHOW_SEARCH_BUTTON_KEY = booleanPreferencesKey("app_list_show_search_button")
        private val APP_GRID_COLUMNS_KEY = intPreferencesKey("app_grid_columns")
        private val APP_GRID_HORIZONTAL_KEY = booleanPreferencesKey("app_grid_horizontal")
        private val APP_GRID_ROWS_KEY = intPreferencesKey("app_grid_rows")
        private val APP_GRID_PAGE_DOTS_KEY = booleanPreferencesKey("app_grid_page_dots")
        private val APP_GRID_ICON_SIZE_KEY = intPreferencesKey("app_grid_icon_size")
        private val APP_GRID_SHOW_LABELS_KEY = booleanPreferencesKey("app_grid_show_labels")
        private val APP_GRID_BAR_POSITION_KEY = stringPreferencesKey("app_grid_bar_position")
        private val APP_GRID_FOLDERS_KEY = stringPreferencesKey("app_grid_folders")
        private val APP_GRID_FOLDERS_ALPHABETICAL_KEY = booleanPreferencesKey("app_grid_folders_alphabetical")
        private val APP_GRID_HIDE_FOLDER_APPS_KEY = booleanPreferencesKey("app_grid_hide_folder_apps")
    }
}
