package com.bisc.freiraum.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bisc.freiraum.data.model.FolderItem
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderItemDao {
    @Query("SELECT * FROM folder_items ORDER BY orderIndex")
    fun observeAll(): Flow<List<FolderItem>>

    /** Payloads of the widgets from other apps placed here. */
    @Query("SELECT payload FROM folder_items WHERE payload LIKE 'source:%'")
    suspend fun sourceWidgetPayloads(): List<String>

    @Query("SELECT COUNT(*) FROM folder_items WHERE folderId = :folderId")
    suspend fun countForFolder(folderId: Long): Int

    @Query("SELECT MAX(orderIndex) FROM folder_items WHERE folderId = :folderId")
    suspend fun maxOrderIndex(folderId: Long): Int?

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId")
    suspend fun itemsForFolder(folderId: Long): List<FolderItem>

    @Insert
    suspend fun insert(item: FolderItem): Long

    @Update
    suspend fun update(item: FolderItem)

    @Update
    suspend fun updateAll(items: List<FolderItem>)

    @Delete
    suspend fun delete(item: FolderItem)

    @Query("DELETE FROM folder_items WHERE type = :type AND payload = :payload")
    suspend fun deleteByTypeAndPayload(type: com.bisc.freiraum.data.model.GridItemType, payload: String)
}
