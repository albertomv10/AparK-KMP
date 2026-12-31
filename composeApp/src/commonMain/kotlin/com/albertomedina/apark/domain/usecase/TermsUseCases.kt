package com.albertomedina.apark.domain.usecase

import com.albertomedina.apark.domain.repository.UserRepository
import com.albertomedina.apark.domain.settings.SettingsRepository
import com.albertomedina.apark.domain.terms.TERMS_VERSION
import com.albertomedina.apark.domain.terms.TermsStatus
import com.albertomedina.apark.domain.terms.termsStatus
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Si una cuenta ha aceptado las normas de uso (spec 037). Primero lo que apuntó este móvil, que es
 * inmediato y no necesita red; si no lo sabe, el servidor, y se apunta. Sin respuesta en
 * [ANSWER_TIMEOUT], [TermsStatus.UNKNOWN]: nadie se queda sin ver dónde está su coche por esto.
 */
class CheckTermsUseCase(
    private val userRepository: UserRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(userId: String): TermsStatus {
        if (settingsRepository.acceptedTerms(userId) >= TERMS_VERSION) return TermsStatus.ACCEPTED
        val accepted = withTimeoutOrNull(ANSWER_TIMEOUT) { userRepository.acceptedTermsVersion(userId).getOrNull() }
        val status = termsStatus(accepted)
        if (accepted != null && status == TermsStatus.ACCEPTED) settingsRepository.setAcceptedTerms(userId, accepted)
        return status
    }

    companion object {
        /**
         * Lo mismo que tarda Firestore en darse por desconectado. Con 3 segundos, un móvil lento recién
         * encendido entraba sin ver las normas. Sin red no se llega a esperar: el fallo es inmediato.
         */
        val ANSWER_TIMEOUT = 10.seconds
    }
}

/**
 * Acepta las normas. Se apunta en el móvil **antes** de escribirlo en la cuenta, porque sin conexión la
 * escritura no termina hasta que vuelva: quien la llama no debe esperarla para seguir. Si el servidor la
 * rechaza, se borra lo apuntado, y la pantalla vuelve a salir en el siguiente arranque.
 */
class AcceptTermsUseCase(
    private val userRepository: UserRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(userId: String): Result<Unit> {
        settingsRepository.setAcceptedTerms(userId, TERMS_VERSION)
        return userRepository.acceptTerms(userId, TERMS_VERSION)
            .onFailure { settingsRepository.setAcceptedTerms(userId, 0) }
    }
}
