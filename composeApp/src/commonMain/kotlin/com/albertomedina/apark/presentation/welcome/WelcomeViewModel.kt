package com.albertomedina.apark.presentation.welcome

import androidx.lifecycle.ViewModel
import com.albertomedina.apark.domain.settings.SettingsRepository

class WelcomeViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    /**
     * Apunta que este móvil ya vio el carrusel. Es `suspend` y no se lanza en `viewModelScope` a
     * propósito: al terminar, la navegación vacía la pila y este ViewModel se destruye, y con él la
     * escritura, si aún no había acabado. Quien llama espera a que termine y luego navega.
     */
    suspend fun markSeen() = settingsRepository.setWelcomeSeen()
}
