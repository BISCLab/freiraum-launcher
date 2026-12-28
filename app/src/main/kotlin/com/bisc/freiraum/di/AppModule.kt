package com.bisc.freiraum.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.bisc.freiraum.data.db.AppOverrideDao
import com.bisc.freiraum.data.db.RowEntryDao
import com.bisc.freiraum.data.db.FreiraumDatabase
import com.bisc.freiraum.data.db.FolderDao
import com.bisc.freiraum.data.DataFiles
import com.bisc.freiraum.data.db.FolderItemDao
import com.bisc.freiraum.data.db.IconPackMappingDao
import com.bisc.freiraum.data.db.LauncherPageDao
import com.bisc.freiraum.data.db.NoteDao
import com.bisc.freiraum.data.db.PageRowDao
import com.bisc.freiraum.data.db.PinnedContactDao
import com.bisc.freiraum.data.db.ActionButtonDao
import com.bisc.freiraum.data.db.PinnedShortcutDao
import com.bisc.freiraum.data.db.PinnedWebsiteDao
import com.bisc.freiraum.data.db.SavedMapTargetDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE saved_map_targets ADD COLUMN address TEXT NOT NULL DEFAULT ''")
    }
}

private val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE page_rows ADD COLUMN clockShowAmPm INTEGER NOT NULL DEFAULT 1")
    }
}

private val MIGRATION_29_30 = object : Migration(29, 30) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `page_rows_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`pageId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, `type` TEXT NOT NULL, `payload` TEXT NOT NULL, " +
                "`spanY` INTEGER NOT NULL, `elementFillMode` TEXT NOT NULL, `fillColor` INTEGER NOT NULL, " +
                "`fillSecondaryColor` INTEGER NOT NULL, `fillMode` TEXT NOT NULL, `fillDirection` TEXT NOT NULL, " +
                "`elementOpacity` REAL NOT NULL, `borderEnabled` INTEGER NOT NULL, `cornerStyle` TEXT NOT NULL, " +
                "`edgeToEdge` INTEGER NOT NULL, `columns` INTEGER NOT NULL, `clockStyle` TEXT NOT NULL, " +
                "`clockDateActionType` TEXT NOT NULL, `clockDateActionPayload` TEXT, `clockTimeActionType` TEXT NOT NULL, " +
                "`clockTimeActionPayload` TEXT, `clockTimeFormat` TEXT NOT NULL, `clockDateFormat` TEXT NOT NULL, " +
                "`clockShowNextAlarm` INTEGER NOT NULL, `clockAlignment` TEXT NOT NULL, " +
                "FOREIGN KEY(`pageId`) REFERENCES `launcher_pages`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        db.execSQL(
            "INSERT INTO page_rows_new (id, pageId, orderIndex, type, payload, spanY, elementFillMode, fillColor, fillSecondaryColor, fillMode, fillDirection, elementOpacity, borderEnabled, cornerStyle, edgeToEdge, columns, clockStyle, clockDateActionType, clockDateActionPayload, clockTimeActionType, clockTimeActionPayload, clockTimeFormat, clockDateFormat, clockShowNextAlarm, clockAlignment) SELECT id, pageId, orderIndex, type, payload, spanY, elementFillMode, fillColor, fillSecondaryColor, fillMode, fillDirection, elementOpacity, borderEnabled, cornerStyle, edgeToEdge, columns, clockStyle, clockDateActionType, clockDateActionPayload, clockTimeActionType, clockTimeActionPayload, clockTimeFormat, clockDateFormat, clockShowNextAlarm, 'center' FROM page_rows"
        )
        db.execSQL("DROP TABLE page_rows")
        db.execSQL("ALTER TABLE page_rows_new RENAME TO page_rows")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_page_rows_pageId` ON `page_rows` (`pageId`)")
    }
}

private val MIGRATION_30_31 = object : Migration(30, 31) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE app_overrides ADD COLUMN iconPackPackage TEXT")
        db.execSQL("ALTER TABLE app_overrides ADD COLUMN iconPackDrawable TEXT")
    }
}

private val MIGRATION_31_32 = object : Migration(31, 32) {
    override fun migrate(db: SupportSQLiteDatabase) {
        for (table in listOf("page_rows", "folder_items")) {
            db.execSQL("ALTER TABLE $table ADD COLUMN elementBorderColor INTEGER")
            db.execSQL("ALTER TABLE $table ADD COLUMN elementBorderWidth REAL NOT NULL DEFAULT 1.0")
            db.execSQL("ALTER TABLE $table ADD COLUMN elementContentColor INTEGER")
        }
    }
}

private val MIGRATION_32_33 = object : Migration(32, 33) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DELETE FROM page_rows WHERE type = 'WIDGET' AND payload = 'calendar'")
        db.execSQL("DELETE FROM folder_items WHERE type = 'WIDGET' AND payload = 'calendar'")
    }
}

private val MIGRATION_33_34 = object : Migration(33, 34) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE page_rows ADD COLUMN heightPx INTEGER")
    }
}

private val MIGRATION_34_35 = object : Migration(34, 35) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN orderIndex INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_35_36 = object : Migration(35, 36) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN hiddenInWidget INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_36_37 = object : Migration(36, 37) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE launcher_pages ADD COLUMN name TEXT")
    }
}

// The old Quick-overview page kind (SIDEBAR) is gone: drop that page and everything pointing at it
// - its own rows/entries, and page-link entries in docks, element boxes and folders.
private val MIGRATION_60_61 = object : Migration(60, 61) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val sidebarIds = "SELECT id FROM launcher_pages WHERE kind = 'SIDEBAR'"
        db.execSQL("DELETE FROM row_entries WHERE type = 'PAGE' AND payload IN (SELECT CAST(id AS TEXT) FROM launcher_pages WHERE kind = 'SIDEBAR')")
        db.execSQL("DELETE FROM folder_items WHERE type = 'PAGE' AND payload IN (SELECT CAST(id AS TEXT) FROM launcher_pages WHERE kind = 'SIDEBAR')")
        db.execSQL("DELETE FROM row_entries WHERE pageRowId IN (SELECT id FROM page_rows WHERE pageId IN ($sidebarIds))")
        db.execSQL("DELETE FROM page_rows WHERE pageId IN ($sidebarIds)")
        db.execSQL("DELETE FROM launcher_pages WHERE kind = 'SIDEBAR'")
    }
}

// Folder widgets get the clock's settings, like widgets on pages.
private val MIGRATION_61_62 = object : Migration(61, 62) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockStyle TEXT NOT NULL DEFAULT 'digital'")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockDateActionType TEXT NOT NULL DEFAULT 'NONE'")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockDateActionPayload TEXT")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockTimeActionType TEXT NOT NULL DEFAULT 'NONE'")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockTimeActionPayload TEXT")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockTimeFormat TEXT NOT NULL DEFAULT 'system'")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockDateFormat TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockShowNextAlarm INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN clockAlignment TEXT NOT NULL DEFAULT 'center'")
    }
}

// Swipe or paging buttons is chosen per widget now.
private val MIGRATION_62_63 = object : Migration(62, 63) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE page_rows ADD COLUMN pagingButtons INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE folder_items ADD COLUMN pagingButtons INTEGER NOT NULL DEFAULT 0")
    }
}

// Apps and elements in a folder sit at fixed places now: orderIndex is the cell, counted across the
// rows. Renumbered here so nothing moves; widgets get their own count, as they sit above the grid.
/** An app can be hidden from the App grid on its own. */
private val MIGRATION_64_65 = object : Migration(64, 65) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE app_overrides ADD COLUMN hiddenFromAppGrid INTEGER NOT NULL DEFAULT 0")
    }
}

/** Categories: a label that apps and other elements carry, with their members. */
private val MIGRATION_65_66 = object : Migration(65, 66) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `iconKey` TEXT, `color` INTEGER, `orderIndex` INTEGER NOT NULL, `rule` TEXT, `ruleParam` TEXT, `manualOrder` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `category_members` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `categoryId` INTEGER NOT NULL, `type` TEXT NOT NULL, `payload` TEXT NOT NULL, `orderIndex` INTEGER NOT NULL, FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_category_members_categoryId` ON `category_members` (`categoryId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_category_members_categoryId_type_payload` ON `category_members` (`categoryId`, `type`, `payload`)")
        db.execSQL("ALTER TABLE folders ADD COLUMN categoryId INTEGER")
    }
}

/** Folders and categories keep their look as a tile in one place, categories the look of their name. */
private val MIGRATION_66_67 = object : Migration(66, 67) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE folders ADD COLUMN tileFace TEXT")
        db.execSQL("ALTER TABLE categories ADD COLUMN tileFace TEXT")
        db.execSQL("ALTER TABLE categories ADD COLUMN nameStyle TEXT")
    }
}

/** Links, places and action buttons keep their look as a tile like folders and categories. */
private val MIGRATION_67_68 = object : Migration(67, 68) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE pinned_websites ADD COLUMN tileFace TEXT")
        db.execSQL("ALTER TABLE saved_map_targets ADD COLUMN tileFace TEXT")
        db.execSQL("ALTER TABLE action_buttons ADD COLUMN tileFace TEXT")
    }
}

/** A folder can have corners of its own when opened. */
private val MIGRATION_68_69 = object : Migration(68, 69) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE folders ADD COLUMN cornerPercent INTEGER")
    }
}

/** Every surface can choose its own effect: what the design gives, none, 3D or a glowing border. */
private val MIGRATION_69_70 = object : Migration(69, 70) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("page_rows", "folders", "folder_items").forEach { table ->
            db.execSQL("ALTER TABLE $table ADD COLUMN elementEffect TEXT NOT NULL DEFAULT 'DESIGN'")
            db.execSQL("ALTER TABLE $table ADD COLUMN elementDepth REAL NOT NULL DEFAULT 0.6")
        }
    }
}

/** The glowing border can have its own color and motion per surface. */
private val MIGRATION_70_71 = object : Migration(70, 71) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("page_rows", "folders", "folder_items").forEach { table ->
            db.execSQL("ALTER TABLE $table ADD COLUMN elementGlowColor INTEGER")
            db.execSQL("ALTER TABLE $table ADD COLUMN elementGlowMotion TEXT")
        }
    }
}

/** A picture of its own as a surface's fill. */
private val MIGRATION_71_72 = object : Migration(71, 72) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("page_rows", "folders", "folder_items").forEach { table ->
            db.execSQL("ALTER TABLE $table ADD COLUMN elementImage TEXT")
            db.execSQL("ALTER TABLE $table ADD COLUMN elementImageLuminance REAL NOT NULL DEFAULT 0.5")
            db.execSQL("ALTER TABLE $table ADD COLUMN elementImageShade REAL NOT NULL DEFAULT 0.0")
        }
    }
}

/** Pages get a place on the page map: the swipeable ones in a row around Home, as they were. */
private val MIGRATION_72_73 = object : Migration(72, 73) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE launcher_pages ADD COLUMN mapX INTEGER")
        db.execSQL("ALTER TABLE launcher_pages ADD COLUMN mapY INTEGER")
        db.execSQL("ALTER TABLE launcher_pages ADD COLUMN edgeImmediate INTEGER NOT NULL DEFAULT 0")
        val row = mutableListOf<Pair<Long, Boolean>>()
        db.query("SELECT id, isHome FROM launcher_pages WHERE kind = 'ROWS' ORDER BY orderIndex, id").use { c ->
            while (c.moveToNext()) row += c.getLong(0) to (c.getInt(1) != 0)
        }
        val home = row.indexOfFirst { it.second }.coerceAtLeast(0)
        row.forEachIndexed { index, (id, _) ->
            db.execSQL("UPDATE launcher_pages SET mapX = ?, mapY = 0 WHERE id = ?", arrayOf<Any>(index - home, id))
        }
    }
}

/** An Element-Box can lie in a folder: what it shows is kept in a folder of its own, marked here. */
private val MIGRATION_73_74 = object : Migration(73, 74) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE folders ADD COLUMN boxOnly INTEGER NOT NULL DEFAULT 0")
    }
}

/** A quick action can open an app shortcut. */
private val MIGRATION_74_75 = object : Migration(74, 75) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE action_buttons ADD COLUMN shortcutPackage TEXT")
        db.execSQL("ALTER TABLE action_buttons ADD COLUMN shortcutId TEXT")
    }
}

private val MIGRATION_63_64 = object : Migration(63, 64) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val rows = mutableListOf<Triple<Long, Long, String>>()
        db.query("SELECT id, folderId, type FROM folder_items ORDER BY folderId, orderIndex, id").use { c ->
            while (c.moveToNext()) rows += Triple(c.getLong(0), c.getLong(1), c.getString(2))
        }
        rows.groupBy { it.second }.values.forEach { items ->
            val (widgets, icons) = items.partition { it.third == "WIDGET" || it.third == "SYSTEM_WIDGET" }
            listOf(widgets, icons).forEach { list ->
                list.forEachIndexed { index, row -> db.execSQL("UPDATE folder_items SET orderIndex = ? WHERE id = ?", arrayOf<Any>(index, row.first)) }
            }
        }
    }
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = DataFiles.SETTINGS)

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext ctx: Context): DataStore<Preferences> = ctx.dataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext ctx: Context): FreiraumDatabase =
        Room.databaseBuilder(ctx, FreiraumDatabase::class.java, DataFiles.DATABASE)
            .addMigrations(
                MIGRATION_27_28, MIGRATION_28_29, MIGRATION_29_30, MIGRATION_30_31, MIGRATION_31_32, MIGRATION_32_33,
                MIGRATION_33_34, MIGRATION_34_35, MIGRATION_35_36, MIGRATION_36_37, MIGRATION_60_61, MIGRATION_61_62,
                MIGRATION_62_63, MIGRATION_63_64, MIGRATION_64_65, MIGRATION_65_66, MIGRATION_66_67, MIGRATION_67_68, MIGRATION_68_69, MIGRATION_69_70, MIGRATION_70_71, MIGRATION_71_72, MIGRATION_72_73, MIGRATION_73_74, MIGRATION_74_75
            )
            // Only a last resort now for jumps with no migration path above (e.g. a much older install
            // skipping several versions at once, or a version older than 27). Every future version bump
            // needs its own explicit Migration added here - that's what actually keeps people's pages,
            // widgets and settings intact across an update instead of silently wiping them.
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides
    fun provideCategoryDao(db: FreiraumDatabase): com.bisc.freiraum.data.db.CategoryDao = db.categoryDao()

    @Provides
    fun provideLauncherPageDao(db: FreiraumDatabase): LauncherPageDao = db.launcherPageDao()

    @Provides
    fun providePageRowDao(db: FreiraumDatabase): PageRowDao = db.pageRowDao()

    @Provides
    fun provideRowEntryDao(db: FreiraumDatabase): RowEntryDao = db.rowEntryDao()

    @Provides
    fun provideFolderDao(db: FreiraumDatabase): FolderDao = db.folderDao()

    @Provides
    fun provideFolderItemDao(db: FreiraumDatabase): FolderItemDao = db.folderItemDao()

    @Provides
    fun provideNoteDao(db: FreiraumDatabase): NoteDao = db.noteDao()

    @Provides
    fun provideIconPackMappingDao(db: FreiraumDatabase): IconPackMappingDao = db.iconPackMappingDao()

    @Provides
    fun provideSavedMapTargetDao(db: FreiraumDatabase): SavedMapTargetDao = db.savedMapTargetDao()

    @Provides
    fun providePinnedWebsiteDao(db: FreiraumDatabase): PinnedWebsiteDao = db.pinnedWebsiteDao()

    @Provides
    fun providePinnedShortcutDao(db: FreiraumDatabase): PinnedShortcutDao = db.pinnedShortcutDao()

    @Provides
    fun provideAppOverrideDao(db: FreiraumDatabase): AppOverrideDao = db.appOverrideDao()

    @Provides
    fun providePinnedContactDao(db: FreiraumDatabase): PinnedContactDao = db.pinnedContactDao()

    @Provides
    fun provideActionButtonDao(db: FreiraumDatabase): ActionButtonDao = db.actionButtonDao()
}
