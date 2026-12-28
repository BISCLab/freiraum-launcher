package com.bisc.freiraum.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bisc.freiraum.data.model.ActionButton
import com.bisc.freiraum.data.model.AppOverride
import com.bisc.freiraum.data.model.Folder
import com.bisc.freiraum.data.model.FolderItem
import com.bisc.freiraum.data.model.IconPackMapping
import com.bisc.freiraum.data.model.LauncherPage
import com.bisc.freiraum.data.model.Note
import com.bisc.freiraum.data.model.PageRow
import com.bisc.freiraum.data.model.PinnedContact
import com.bisc.freiraum.data.model.PinnedShortcut
import com.bisc.freiraum.data.model.PinnedWebsite
import com.bisc.freiraum.data.model.RowEntry
import com.bisc.freiraum.data.model.SavedMapTarget

@Database(
    entities = [
        LauncherPage::class, PageRow::class, RowEntry::class, Folder::class, FolderItem::class,
        Note::class, IconPackMapping::class, SavedMapTarget::class, PinnedWebsite::class,
        PinnedShortcut::class, AppOverride::class,
        PinnedContact::class, ActionButton::class,
        com.bisc.freiraum.data.model.Category::class, com.bisc.freiraum.data.model.CategoryMember::class
    ],
    version = 80,
    exportSchema = true,
    autoMigrations = [
        androidx.room.AutoMigration(from = 75, to = 76, spec = DropPartPictures::class),
        androidx.room.AutoMigration(from = 76, to = 77),
        androidx.room.AutoMigration(from = 77, to = 78),
        androidx.room.AutoMigration(from = 78, to = 79),
        androidx.room.AutoMigration(from = 79, to = 80, spec = DropFrost::class)
    ]
)
@TypeConverters(Converters::class)
abstract class FreiraumDatabase : RoomDatabase() {
    abstract fun launcherPageDao(): LauncherPageDao
    abstract fun pageRowDao(): PageRowDao
    abstract fun rowEntryDao(): RowEntryDao
    abstract fun folderDao(): FolderDao
    abstract fun folderItemDao(): FolderItemDao
    abstract fun noteDao(): NoteDao
    abstract fun iconPackMappingDao(): IconPackMappingDao
    abstract fun savedMapTargetDao(): SavedMapTargetDao
    abstract fun pinnedWebsiteDao(): PinnedWebsiteDao
    abstract fun pinnedShortcutDao(): PinnedShortcutDao
    abstract fun appOverrideDao(): AppOverrideDao
    abstract fun pinnedContactDao(): PinnedContactDao
    abstract fun actionButtonDao(): ActionButtonDao
    abstract fun categoryDao(): CategoryDao
}

/** Pictures as the fill of a part are gone: their columns go too. */
@androidx.room.DeleteColumn.Entries(
    androidx.room.DeleteColumn(tableName = "page_rows", columnName = "elementImage"),
    androidx.room.DeleteColumn(tableName = "page_rows", columnName = "elementImageLuminance"),
    androidx.room.DeleteColumn(tableName = "page_rows", columnName = "elementImageShade"),
    androidx.room.DeleteColumn(tableName = "folders", columnName = "elementImage"),
    androidx.room.DeleteColumn(tableName = "folders", columnName = "elementImageLuminance"),
    androidx.room.DeleteColumn(tableName = "folders", columnName = "elementImageShade"),
    androidx.room.DeleteColumn(tableName = "folder_items", columnName = "elementImage"),
    androidx.room.DeleteColumn(tableName = "folder_items", columnName = "elementImageLuminance"),
    androidx.room.DeleteColumn(tableName = "folder_items", columnName = "elementImageShade")
)
class DropPartPictures : androidx.room.migration.AutoMigrationSpec

/** Frosted glass is gone again. */
@androidx.room.DeleteColumn.Entries(
    androidx.room.DeleteColumn(tableName = "page_rows", columnName = "elementFrost"),
    androidx.room.DeleteColumn(tableName = "folders", columnName = "elementFrost"),
    androidx.room.DeleteColumn(tableName = "folder_items", columnName = "elementFrost")
)
class DropFrost : androidx.room.migration.AutoMigrationSpec
