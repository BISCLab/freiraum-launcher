package com.bisc.freiraum.data.repository

import com.bisc.freiraum.data.db.SavedMapTargetDao
import com.bisc.freiraum.data.model.SavedMapTarget
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class MapsRepository @Inject constructor(
    private val dao: SavedMapTargetDao
) {
    val targets: Flow<List<SavedMapTarget>> = dao.observeAll()

    suspend fun add(label: String, lat: Double, lon: Double, address: String = ""): Long =
        dao.insert(SavedMapTarget(label = label, lat = lat, lon = lon, address = address))

    suspend fun update(target: SavedMapTarget) {
        dao.update(target)
    }

    suspend fun remove(target: SavedMapTarget) {
        dao.delete(target)
    }
}
