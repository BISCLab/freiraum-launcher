package com.bisc.freiraum.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.bisc.freiraum.data.model.PageRow
import kotlinx.coroutines.flow.Flow

@Dao
interface PageRowDao {
    @Query("SELECT * FROM page_rows")
    fun observeAll(): Flow<List<PageRow>>

    /** Payloads of the widgets from other apps placed here. */
    @Query("SELECT payload FROM page_rows WHERE payload LIKE 'source:%'")
    suspend fun sourceWidgetPayloads(): List<String>

    @Query("SELECT * FROM page_rows WHERE pageId = :pageId ORDER BY orderIndex")
    suspend fun getForPage(pageId: Long): List<PageRow>

    @Query("SELECT * FROM page_rows WHERE id = :id")
    suspend fun getById(id: Long): PageRow?

    @Query("SELECT MAX(orderIndex) FROM page_rows WHERE pageId = :pageId")
    suspend fun maxOrderIndex(pageId: Long): Int?

    @Insert
    suspend fun insert(row: PageRow): Long

    @Update
    suspend fun update(row: PageRow)

    @Update
    suspend fun updateAll(rows: List<PageRow>)

    @Delete
    suspend fun delete(row: PageRow)
}
