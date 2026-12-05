package com.bisc.flauncher.data.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.net.Uri
import com.bisc.flauncher.data.model.BackgroundConfig
import com.bisc.flauncher.data.model.BackgroundSource
import com.bisc.flauncher.data.model.ColorFill
import com.bisc.flauncher.data.model.LauncherPageKind
import com.bisc.flauncher.data.repository.PageContentRepository
import com.bisc.flauncher.data.settings.SettingsRepository
import com.bisc.flauncher.ui.theme.backgroundColorFor
import com.bisc.flauncher.ui.theme.isDark
import com.bisc.flauncher.util.BackgroundImageStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/** A set of backgrounds, one per page, from a `.freiraum-wallpapers` file. */
data class WallpaperPack(
    val id: String,
    val name: String,
    val nameDe: String? = null,
    val author: String = "",
    val version: String = "",
    /** Made for dark mode (true), light mode (false) or either (null). */
    val dark: Boolean? = null,
    /** By role: home, appList, search, appGrid, lock. */
    val images: Map<String, File> = emptyMap(),
    /** For further pages, in their order. */
    val extras: List<File> = emptyList(),
    /** A theme brings a design that goes with its pictures; null for a plain wallpaper pack. */
    val design: com.bisc.flauncher.data.design.Design? = null,
    /** Comes with the app and can't be removed. */
    val bundled: Boolean = false
) {
    fun displayName(german: Boolean): String = if (german && !nameDe.isNullOrBlank()) nameDe else name
    val preview: File? get() = images["home"] ?: images.values.firstOrNull()
    val lock: File? get() = images["lock"]
}

/**
 * Wallpaper packs: the bundled ones (assets/wallpaper_packs, unpacked once per app update) and the
 * installed ones (`files/wallpaper_packs/<id>/`), applying one to the pages, and the plain matte
 * backgrounds without pictures. More packs are downloaded in the browser; Freiraum has no internet
 * access.
 *
 * pack.json (format 1): id, name, name_de, author, version, dark, wallpapers { home, appList,
 * search, appGrid, lock }, extras [ ... ]. Every picture sits next to pack.json. A theme also has a
 * design.json (the design format) next to it; installing the pack installs that design too.
 */
@Singleton
class WallpaperPackRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val pageContentRepository: PageContentRepository,
    private val designRepository: com.bisc.flauncher.data.design.DesignRepository
) {
    private val _packs = MutableStateFlow<List<WallpaperPack>>(emptyList())
    val packs: StateFlow<List<WallpaperPack>> = _packs.asStateFlow()

    private val root get() = File(context.filesDir, PACKS_DIR)
    /** Not in backups: the app brings them again. */
    private val bundledRoot get() = File(context.noBackupFilesDir, PACKS_DIR)

    suspend fun refresh() = withContext(Dispatchers.IO) {
        val bundledIds = unpackBundled()
        val bundled = bundledIds.mapNotNull { id -> runCatching { load(File(bundledRoot, id), bundled = true) }.getOrNull() }
        // A pack that once had to be downloaded now comes with the app: the old copy goes.
        root.listFiles().orEmpty().filter { it.isDirectory && it.name in bundledIds }.forEach { it.deleteRecursively() }
        val installed = root.listFiles().orEmpty()
            .filter { it.isDirectory }
            .mapNotNull { dir -> runCatching { load(dir) }.getOrNull() }
            .sortedBy { it.name.lowercase() }
        _packs.value = bundled + installed
    }

    /** Copies the bundled packs out of the APK, once after each install or update, since pictures
     *  are read as files. Returns their ids. */
    private fun unpackBundled(): List<String> {
        val ids = context.assets.list(PACKS_DIR).orEmpty().sorted()
        val stamp = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime.toString() }.getOrDefault("")
        val stampFile = File(bundledRoot, STAMP)
        if (stampFile.isFile && stampFile.readText() == stamp && ids.all { File(bundledRoot, it).isDirectory }) return ids
        bundledRoot.deleteRecursively()
        ids.forEach { id ->
            val dir = File(bundledRoot, id).apply { mkdirs() }
            context.assets.list("$PACKS_DIR/$id").orEmpty().forEach { name ->
                context.assets.open("$PACKS_DIR/$id/$name").use { input -> File(dir, name).outputStream().use { input.copyTo(it) } }
            }
        }
        stampFile.writeText(stamp)
        return ids
    }

    private fun load(dir: File, bundled: Boolean = false): WallpaperPack {
        val json = JSONObject(File(dir, PACK_JSON).readText())
        require(json.optInt("format", -1) == FORMAT) { "Unsupported pack format" }
        fun file(name: String?): File? = name?.takeIf { it.isNotBlank() && SAFE_IMAGE.matches(it) }?.let { File(dir, it) }?.takeIf { it.isFile }
        val wallpapers = json.optJSONObject("wallpapers")
        return WallpaperPack(
            id = json.getString("id"),
            name = json.optString("name", json.getString("id")),
            nameDe = json.optString("name_de").ifBlank { null },
            author = json.optString("author"),
            version = json.optString("version"),
            dark = if (json.has("dark")) json.getBoolean("dark") else null,
            images = ROLES.mapNotNull { role -> file(wallpapers?.optString(role))?.let { role to it } }.toMap(),
            extras = json.optJSONArray("extras")?.let { a -> (0 until a.length()).mapNotNull { file(a.optString(it)) } }.orEmpty(),
            design = File(dir, DESIGN_JSON).takeIf { it.isFile }?.let { runCatching { com.bisc.flauncher.data.design.DesignJson.parse(JSONObject(it.readText())) }.getOrNull() },
            bundled = bundled
        )
    }

    /** Installs a pack file. Returns its name, or null if it isn't a valid pack. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        val staging = File(context.cacheDir, "pack_import").apply { deleteRecursively(); mkdirs() }
        try {
            var total = 0L
            var count = 0
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val name = entry.name
                        if (name.contains("..") || (name != PACK_JSON && name != DESIGN_JSON && !SAFE_IMAGE.matches(name))) return@withContext null
                        if (++count > MAX_ENTRIES) return@withContext null
                        File(staging, name).outputStream().use { os ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = zip.read(buffer)
                                if (n < 0) break
                                total += n
                                if (total > MAX_TOTAL_BYTES) return@withContext null
                                os.write(buffer, 0, n)
                            }
                        }
                    }
                }
            } ?: return@withContext null
            val pack = runCatching { load(staging) }.getOrNull() ?: return@withContext null
            if (pack.images.isEmpty() && pack.extras.isEmpty()) return@withContext null
            val id = pack.id.lowercase().replace(Regex("[^a-z0-9-]"), "-").take(40).ifBlank { return@withContext null }
            val target = File(root, id)
            target.deleteRecursively()
            root.mkdirs()
            staging.copyRecursively(target, overwrite = true)
            // A theme: its design shows up under Designs as well.
            pack.design?.let { designRepository.install(it) }
            refresh()
            pack.name
        } finally {
            staging.deleteRecursively()
        }
    }

    suspend fun delete(pack: WallpaperPack) = withContext(Dispatchers.IO) {
        if (pack.bundled) return@withContext
        // The pictures in use are copies, so the pages keep them.
        File(root, pack.id).deleteRecursively()
        if (settingsRepository.activeWallpaperPackId.first() == pack.id) settingsRepository.setActiveWallpaperPackId(null)
        refresh()
    }

    /** Puts the pack's pictures on the pages: Home together with the pages beside it, App list,
     *  Text search and App grid. The extra pictures are not placed on their own. */
    suspend fun apply(pack: WallpaperPack, lockScreen: Boolean) = withContext(Dispatchers.IO) {
        val pages = pageContentRepository.allPages.first()
        val home = pages.firstOrNull { it.isHome }
        fun image(file: File?, key: String): BackgroundConfig? = file?.let { BackgroundImageStore.save(context, Uri.fromFile(it), key) }
            ?.let { BackgroundConfig(source = BackgroundSource.IMAGE, imagePath = it) }

        image(pack.images["home"] ?: pack.preview, "global")?.let { settingsRepository.setGlobalBackground(it) }
        home?.let { page -> setPage(page.id, image(pack.images["home"], "page_${page.id}")) }
        pages.firstOrNull { it.kind == LauncherPageKind.APP_LIST }?.let { page -> setPage(page.id, image(pack.images["appList"], "page_${page.id}")) }
        pages.firstOrNull { it.kind == LauncherPageKind.APP_GRID }?.let { page -> setPage(page.id, image(pack.images["appGrid"], "page_${page.id}")) }
        // Packs made before the Categories page have no picture of their own for it: the App grid's fits.
        pages.firstOrNull { it.kind == LauncherPageKind.CATEGORIES }?.let { page -> setPage(page.id, image(pack.images["categories"] ?: pack.images["appGrid"], "page_${page.id}")) }
        val search = image(pack.images["search"], SettingsRepository.SEARCH_BACKGROUND_KEY)
        if (search != null) settingsRepository.setSearchBackgroundConfig(search) else settingsRepository.clearSearchBackgroundConfig()
        // The pages beside Home belong to it: they show the same picture (the global one).
        pages.filter { it.kind == LauncherPageKind.ROWS && !it.isHome }.forEach { page -> setPage(page.id, null) }
        if (lockScreen) pack.lock?.let { file ->
            runCatching { file.inputStream().use { WallpaperManager.getInstance(context).setStream(it, null, true, WallpaperManager.FLAG_LOCK) } }
        }
        settingsRepository.setActiveWallpaperPackId(pack.id)
    }

    /** No pictures: matte black in dark mode, chalk white in light mode, on every page. */
    suspend fun applyPlain() = withContext(Dispatchers.IO) {
        val isDark = settingsRepository.theme.first().isDark(context)
        settingsRepository.setGlobalBackground(BackgroundConfig(source = BackgroundSource.COLOR, fill = ColorFill(color = backgroundColorFor(isDark))))
        pageContentRepository.allPages.first().forEach { page -> setPage(page.id, null) }
        settingsRepository.clearSearchBackgroundConfig()
        settingsRepository.setActiveWallpaperPackId(PLAIN)
    }

    private suspend fun setPage(pageId: Long, config: BackgroundConfig?) {
        if (config != null) settingsRepository.setPageBackgroundConfig(pageId, config)
        else {
            BackgroundImageStore.delete(context, "page_$pageId")
            settingsRepository.clearPageBackgroundConfig(pageId)
        }
    }

    companion object {
        const val PACKS_DIR = "wallpaper_packs"
        /** Stands for "no pictures" as the active pack. */
        const val PLAIN = ""
        private const val PACK_JSON = "pack.json"
        private const val DESIGN_JSON = "design.json"
        private const val STAMP = ".unpacked"
        private const val FORMAT = 1
        private const val MAX_ENTRIES = 32
        private const val MAX_TOTAL_BYTES = 80L * 1024 * 1024
        private val ROLES = listOf("home", "appList", "search", "appGrid", "lock")
        private val SAFE_IMAGE = Regex("^[A-Za-z0-9._-]+\\.(png|jpg|jpeg|webp)$")
    }
}
