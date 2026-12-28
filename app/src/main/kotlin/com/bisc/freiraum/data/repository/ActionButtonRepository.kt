package com.bisc.freiraum.data.repository

import com.bisc.freiraum.data.db.ActionButtonDao
import com.bisc.freiraum.data.model.ActionButton
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ActionButtonRepository @Inject constructor(
    private val dao: ActionButtonDao
) {
    val actionButtons: Flow<List<ActionButton>> = dao.observeAll()

    suspend fun add(button: ActionButton): Long = dao.insert(button)

    suspend fun update(button: ActionButton) {
        dao.update(button)
    }

    suspend fun remove(button: ActionButton) {
        dao.delete(button)
    }
}
