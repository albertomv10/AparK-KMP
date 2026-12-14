package com.albertomedina.apark.regulated

import com.albertomedina.apark.data.settings.decodeReminders
import com.albertomedina.apark.data.settings.encodeReminders
import com.albertomedina.apark.domain.model.RegulatedStatus
import com.albertomedina.apark.domain.model.ScheduledReminder
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.regulatedEndAt
import com.albertomedina.apark.domain.model.regulatedEndIn
import com.albertomedina.apark.domain.model.regulatedStatus
import com.albertomedina.apark.domain.model.reminderOptions
import com.albertomedina.apark.domain.model.reminderTrigger
import com.albertomedina.apark.domain.model.remindersToCancel
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** El aparcamiento regulado (spec 030): la hora de fin, las antelaciones y la reconciliación. */
class RegulatedParkingTest {

    private val madrid = TimeZone.of("Europe/Madrid")
    private fun at(day: Int, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(2026, 12, day, hour, minute).toInstant(madrid)

    @Test
    fun unaHoraQueAunNoHaLlegadoEsHoy() {
        assertEquals(at(14, 21), regulatedEndAt(LocalTime(21, 0), at(14, 18, 30), madrid))
    }

    @Test
    fun unaHoraQueYaPasoEsManana() {
        // Aparcar de noche y mover el coche antes de las 9:00 de la mañana.
        assertEquals(at(15, 9), regulatedEndAt(LocalTime(9, 0), at(14, 23, 40), madrid))
    }

    @Test
    fun laHoraExactaDeAhoraEsManana() {
        assertEquals(at(15, 9), regulatedEndAt(LocalTime(9, 0), at(14, 9), madrid))
    }

    @Test
    fun cruzandoLaMedianoche() {
        assertEquals(at(15, 0, 30), regulatedEndAt(LocalTime(0, 30), at(14, 23, 50), madrid))
    }

    @Test
    fun unAtajoQuitaLosSegundos() {
        val now = Instant.fromEpochMilliseconds(at(14, 9, 7).toEpochMilliseconds() + 42_000)
        assertEquals(at(14, 9, 37), regulatedEndIn(30.minutes, now))
        assertEquals(at(14, 11, 7), regulatedEndIn(2.hours, now))
    }

    @Test
    fun soloSeOfrecenLasAntelacionesQueDanTiempo() {
        assertEquals(listOf(5, 10, 15, 30), reminderOptions(at(14, 10), at(14, 9)))
        assertEquals(listOf(5, 10, 15), reminderOptions(at(14, 9, 20), at(14, 9)))
        assertEquals(emptyList(), reminderOptions(at(14, 9, 4), at(14, 9)))
    }

    @Test
    fun elAvisoSuenaAntes() {
        assertEquals(at(14, 8, 50), reminderTrigger(at(14, 9), 10))
    }

    @Test
    fun sinHoraNoHayEstado() {
        assertNull(regulatedStatus(null, at(14, 9), madrid))
    }

    @Test
    fun hastaHoyYHastaManana() {
        assertEquals(
            RegulatedStatus.Until(LocalTime(21, 0), 0),
            regulatedStatus(at(14, 21).toEpochMilliseconds(), at(14, 18), madrid)
        )
        assertEquals(
            RegulatedStatus.Until(LocalTime(9, 0), 1),
            regulatedStatus(at(15, 9).toEpochMilliseconds(), at(14, 23), madrid)
        )
    }

    @Test
    fun terminadoHoyYAyer() {
        assertEquals(
            RegulatedStatus.Ended(LocalTime(9, 0), 0),
            regulatedStatus(at(14, 9).toEpochMilliseconds(), at(14, 10), madrid)
        )
        assertEquals(
            RegulatedStatus.Ended(LocalTime(23, 0), -1),
            regulatedStatus(at(13, 23).toEpochMilliseconds(), at(14, 1), madrid)
        )
    }

    @Test
    fun loQueTerminoHaceMasDeDoceHorasNoSeEnsena() {
        assertNull(regulatedStatus(at(13, 20).toEpochMilliseconds(), at(14, 9), madrid))
    }

    private fun vehicle(id: String, until: Long?) =
        Vehicle(id = id, lastLocation = Vehicle.LocationModel(timestamp = 1, regulatedUntil = until))

    private fun reminder(id: String, until: Long) =
        ScheduledReminder(vehicleId = id, until = until, minutesBefore = 10, asAlarm = false)

    @Test
    fun laReconciliacionCancelaLoQueYaNoVale() {
        val scheduled = listOf(
            reminder("sigue", 1_000),
            reminder("aparcadoOtraVez", 2_000),
            reminder("cambiada", 3_000),
            reminder("borrado", 4_000)
        )
        val vehicles = listOf(
            vehicle("sigue", 1_000),
            vehicle("aparcadoOtraVez", null),
            vehicle("cambiada", 3_500)
        )
        assertEquals(listOf("aparcadoOtraVez", "cambiada", "borrado"), remindersToCancel(scheduled, vehicles))
    }

    @Test
    fun elAlmacenGuardaYLeeLosAvisos() {
        val saved = mapOf("a" to reminder("a", 1_000).copy(title = "Coche", text = "Termina a las 9:00"))
        assertEquals(saved, decodeReminders(encodeReminders(saved)))
    }

    @Test
    fun algoIlegibleCuentaComoVacio() {
        assertEquals(emptyMap(), decodeReminders("{esto no es json"))
        assertEquals(emptyMap(), decodeReminders(null))
    }
}
