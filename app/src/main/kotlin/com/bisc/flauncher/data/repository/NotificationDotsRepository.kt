package com.bisc.flauncher.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** The apps that have notifications right now, by package, with how many; only which apps and how
 *  many, never what they say. Filled by [com.bisc.flauncher.util.NowPlayingListenerService] while
 *  notification access is on. */
@Singleton
class NotificationDotsRepository @Inject constructor() {
    private val _counts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val counts: StateFlow<Map<String, Int>> = _counts.asStateFlow()

    fun set(counts: Map<String, Int>) {
        if (_counts.value != counts) _counts.value = counts
    }
}
