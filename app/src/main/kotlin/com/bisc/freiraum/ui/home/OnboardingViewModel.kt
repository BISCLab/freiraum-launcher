package com.bisc.freiraum.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bisc.freiraum.data.design.DesignRepository
import com.bisc.freiraum.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
/** What the welcome tour does besides the shared settings pieces: the design it always has. */
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val designRepository: DesignRepository
) : ViewModel() {

    /** Freiraum's own look follows the tour's light/dark switch, unless another design is in use. */
    fun followMode(dark: Boolean) = viewModelScope.launch {
        val active = settingsRepository.activeDesignId.first()
        val wanted = if (dark) "modern-dark" else "modern-light"
        if (active != wanted && (active == null || active.startsWith("modern-"))) applyModern(dark)
    }

    private suspend fun applyModern(dark: Boolean) {
        designRepository.refresh()
        designRepository.designs.value.firstOrNull { it.id == if (dark) "modern-dark" else "modern-light" }?.let { designRepository.apply(it) }
    }

}
