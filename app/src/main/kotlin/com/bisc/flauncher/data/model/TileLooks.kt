package com.bisc.flauncher.data.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The look a kind's tiles take from its basic settings, while one of them has no own look. */
class TileLookSlot {
    /** As saved; null = the plain default. */
    var saved by mutableStateOf<TileFace?>(null)
    private var preview by mutableStateOf<TileFace?>(null)
    private var previewing by mutableStateOf(false)

    /** What is drawn: the settings' draft while its page is open, else the saved one. */
    val current: TileFace? get() = if (previewing) preview else saved

    fun showPreview(face: TileFace?) { preview = face; previewing = true }
    fun endPreview() { previewing = false; preview = null }
}

/** The basic settings' tile look per kind: links, places, quick actions, folders, categories.
 *  Snapshot state, so every tile drawn with [TileFace.over] follows a change at once. */
object TileLooks {
    val website = TileLookSlot()
    val place = TileLookSlot()
    val action = TileLookSlot()
    val folder = TileLookSlot()
    val category = TileLookSlot()

    /** By the name designs and the settings store them under. */
    val byName: Map<String, TileLookSlot> = mapOf("website" to website, "place" to place, "action" to action, "folder" to folder, "category" to category)
}
