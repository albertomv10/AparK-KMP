package com.albertomedina.apark.presentation.splash

import androidx.lifecycle.ViewModel
import com.albertomedina.apark.domain.repository.AuthRepository
import com.albertomedina.apark.domain.settings.SettingsRepository
import kotlinx.coroutines.flow.first

class SplashViewModel(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    /** Adónde ir: lee la sesión y, sin ella, si este móvil ya vio el carrusel. */
    suspend fun destination(): StartDestination {
        val loggedIn = authRepository.isUserLoggedIn()
        val verified = loggedIn && authRepository.isUserEmailVerified()
        if (loggedIn && verified) return StartDestination.Home
        return startDestination(loggedIn, verified, settingsRepository.welcomeSeen.first())
    }
}
