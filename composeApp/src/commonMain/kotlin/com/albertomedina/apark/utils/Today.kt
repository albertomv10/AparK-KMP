package com.albertomedina.apark.utils

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * El día de hoy en el huso del móvil, que se vuelve a emitir cuando cambia (spec 025): un vencimiento
 * entra en «Pendiente» el día que le toca aunque no cambie ningún dato. Mira la hora cada [every]: es
 * barato, y no depende de que un temporizador hasta medianoche sobreviva a que el móvil se duerma.
 */
fun todayFlow(
    clock: Clock = Clock.System,
    timeZone: () -> TimeZone = { TimeZone.currentSystemDefault() },
    every: Duration = 1.minutes
): Flow<LocalDate> = flow {
    while (true) {
        emit(clock.todayIn(timeZone()))
        delay(every)
    }
}.distinctUntilChanged()
