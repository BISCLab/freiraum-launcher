package com.bisc.freiraum.data.repository

import com.bisc.freiraum.data.db.PinnedWebsiteDao
import com.bisc.freiraum.data.model.PinnedWebsite
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class WebsiteRepository @Inject constructor(
    private val dao: PinnedWebsiteDao
) {
    val websites: Flow<List<PinnedWebsite>> = dao.observeAll()

    suspend fun add(label: String, url: String): Long =
        dao.insert(PinnedWebsite(label = label, url = url))

    suspend fun update(website: PinnedWebsite) {
        dao.update(website)
    }

    suspend fun remove(website: PinnedWebsite) {
        dao.delete(website)
    }
}
