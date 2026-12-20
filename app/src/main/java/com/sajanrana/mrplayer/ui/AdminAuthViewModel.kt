package com.sajanrana.mrplayer.ui

import androidx.lifecycle.ViewModel
import com.sajanrana.mrplayer.data.repository.AdminAuthRepository
import com.sajanrana.mrplayer.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AdminAuthViewModel @Inject constructor(
    val auth: AdminAuthRepository,
    val settings: SettingsRepository
) : ViewModel()
