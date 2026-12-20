package com.sajanrana.mrplayer.theme

import com.sajanrana.mrplayer.data.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemeManager @Inject constructor(private val settingsRepository: SettingsRepository) {
    private val ambient = MutableStateFlow(
        settingsRepository.loadAmbient() ?: EmptyAmbiance
    )

    val current: Flow<ResolvedTheme> = combine(
        settingsRepository.settings, ambient
    ) { settings, colors -> resolveTheme(settings, colors) }

    fun setAmbiance(colors: AmbientColors) {
        ambient.value = colors
        settingsRepository.saveAmbient(colors)
    }

    fun clearAmbiance() {
        ambient.value = EmptyAmbiance
    }
}
