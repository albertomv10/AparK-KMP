package com.albertomedina.apark.reminders

import com.albertomedina.apark.domain.model.OpenIncidents
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.VehicleReminders
import com.albertomedina.apark.domain.model.daysLeft
import com.albertomedina.apark.domain.model.isWarning
import com.albertomedina.apark.domain.model.parseDay
import com.albertomedina.apark.domain.model.pendingCount
import com.albertomedina.apark.domain.model.pendingOf
import com.albertomedina.apark.domain.model.proposedNextDue
import com.albertomedina.apark.domain.model.soonestFirst
import com.albertomedina.apark.domain.model.Incident
import com.albertomedina.apark.domain.repository.ReminderRepository
import com.albertomedina.apark.domain.usecase.CompleteReminderUseCase
import com.albertomedina.apark.domain.usecase.normalized
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Los vencimientos (spec 025): fechas, propuestas, «Pendiente» y la chapita. */
class RemindersTest {

    private val today = LocalDate(2026, 12, 9)

    private fun reminder(id: String, kind: String, due: String, title: String = "") =
        Reminder(id = id, kind = kind, title = title, dueDate = due)

    @Test
    fun `un tipo desconocido es uno personalizado`() {
        assertEquals(ReminderKind.ITV, ReminderKind.fromCode("itv"))
        assertEquals(ReminderKind.CUSTOM, ReminderKind.fromCode("oil_change"))
        assertEquals(listOf("itv", "service", "insurance", "tax"), ReminderKind.FIXED.map { it.code })
    }

    @Test
    fun `las fechas se leen como días sin hora y lo que no lo es no cuenta`() {
        assertEquals(LocalDate(2027, 3, 3), parseDay("2027-03-03"))
        assertNull(parseDay(""))
        assertNull(parseDay("3/3/2027"))
        assertNull(reminder("x", "tax", "mal").daysLeft(today))
    }

    @Test
    fun `avisa vencido o a 30 días o menos`() {
        assertEquals(30, reminder("a", "tax", "2027-01-08").daysLeft(today))
        assertTrue(reminder("a", "tax", "2027-01-08").isWarning(today))
        assertFalse(reminder("b", "tax", "2027-01-09").isWarning(today))
        assertTrue(reminder("c", "tax", "2026-12-09").isWarning(today))
        assertEquals(-3, reminder("d", "tax", "2026-12-06").daysLeft(today))
        assertTrue(reminder("d", "tax", "2026-12-06").isWarning(today))
    }

    @Test
    fun `el más próximo primero y los que no tienen fecha al final`() {
        val sorted = listOf(
            reminder("lejos", "tax", "2027-06-01"),
            reminder("mal", "custom", "x", title = "Raro"),
            reminder("cerca", "itv", "2027-01-01")
        ).soonestFirst()
        assertEquals(listOf("cerca", "lejos", "mal"), sorted.map { it.id })
    }

    @Test
    fun `al guardar el nombre solo en uno personalizado y los kilómetros solo en la revisión`() {
        val custom = Reminder("", "custom", title = "  Zona azul  ", dueDate = "2027-01-01", note = " nota ").normalized()
        assertEquals("Zona azul", custom.title)
        assertEquals("nota", custom.note)
        assertEquals("", Reminder("", "tax", title = "Impuesto", dueDate = "2027-01-01").normalized().title)
        assertEquals("x".repeat(40), Reminder("", "custom", title = "x".repeat(50), dueDate = "2027-01-01").normalized().title)
        assertEquals(120000, Reminder("", "service", dueDate = "2027-01-01", dueKm = 120000).normalized().dueKm)
        assertNull(Reminder("", "tax", dueDate = "2027-01-01", dueKm = 120000).normalized().dueKm)
        assertNull(Reminder("", "service", dueDate = "2027-01-01", dueKm = -5).normalized().dueKm)
    }

    @Test
    fun `al marcarlo como hecho se propone la siguiente`() {
        val done = LocalDate(2027, 2, 20)
        // ITV de un turismo de 2020, pasada en los 30 días antes: dos años desde la caducidad.
        assertEquals(
            LocalDate(2029, 3, 3),
            reminder("itv", "itv", "2027-03-03").proposedNextDue("car", "2020-03-03", done)
        )
        // ITV sin reglas: un año después de la que tenía.
        assertEquals(
            LocalDate(2028, 3, 3),
            reminder("itv", "itv", "2027-03-03").proposedNextDue("van", "2020-03-03", done)
        )
        assertEquals(
            LocalDate(2028, 3, 3),
            reminder("itv", "itv", "2027-03-03").proposedNextDue("car", "", done)
        )
        // Revisión, seguro e impuesto: un año después de la que tenía.
        assertEquals(LocalDate(2028, 1, 15), reminder("tax", "tax", "2027-01-15").proposedNextDue("car", "", done))
        // Uno personalizado: ninguna.
        assertNull(reminder("z", "custom", "2027-01-15", title = "Zona").proposedNextDue("car", "", done))
    }

    @Test
    fun `hecho con siguiente cambia las fechas y sin siguiente lo borra`() = runTest {
        val repository = RecordingReminders()
        val complete = CompleteReminderUseCase(repository)
        complete("coche", reminder("itv", "itv", "2027-03-03"), LocalDate(2027, 2, 20), LocalDate(2029, 3, 3))
        assertEquals("2029-03-03", repository.updated.single().dueDate)
        assertEquals("2027-02-20", repository.updated.single().lastDoneDate)

        complete("coche", reminder("z", "custom", "2027-01-15", title = "Zona"), LocalDate(2027, 1, 10), null)
        assertEquals(listOf("z"), repository.deleted)
    }

    private val furgo = Vehicle(id = "furgo", name = "Furgoneta")
    private val ibiza = Vehicle(id = "ibiza", name = "Ibiza")

    private fun noIncidents(vararg ids: String): Map<String, OpenIncidents> =
        ids.associateWith { OpenIncidents.Loaded(emptyList()) }

    @Test
    fun `en Pendiente los que avisan el más próximo primero antes que las incidencias`() {
        val pending = pendingOf(
            listOf(furgo, ibiza),
            mapOf(
                "furgo" to OpenIncidents.Loaded(listOf(Incident(id = "gasolina", type = "low_fuel", createdAt = 5))),
                "ibiza" to OpenIncidents.Loaded(emptyList())
            ),
            mapOf(
                "furgo" to VehicleReminders.Loaded(
                    listOf(reminder("seguro", "insurance", "2026-12-06"), reminder("lejos", "tax", "2027-06-01"))
                ),
                "ibiza" to VehicleReminders.Loaded(listOf(reminder("itv", "itv", "2026-12-21")))
            ),
            today
        )
        assertEquals(listOf("seguro", "itv"), pending.reminders.map { it.reminder.id })
        assertEquals(listOf(-3, 12), pending.reminders.map { it.daysLeft })
        assertEquals(listOf("Furgoneta", "Ibiza"), pending.reminders.map { it.vehicleName })
        assertEquals(listOf("gasolina"), pending.incidents.map { it.incident.id })
        assertTrue(pending.complete)
        assertFalse(pending.failed)
        assertFalse(pending.isEmpty)
    }

    @Test
    fun `sin la respuesta de los vencimientos no se sabe si está todo en orden`() {
        val pending = pendingOf(listOf(furgo), noIncidents("furgo"), emptyMap(), today)
        assertFalse(pending.complete)
        assertTrue(pending.isEmpty)
    }

    @Test
    fun `si fallan los vencimientos de un vehículo se dice y lo de un vehículo que ya no está no cuenta`() {
        val pending = pendingOf(
            listOf(furgo, ibiza),
            noIncidents("furgo", "ibiza"),
            mapOf(
                "furgo" to VehicleReminders.Failed,
                "ibiza" to VehicleReminders.Loaded(emptyList()),
                "fuera" to VehicleReminders.Loaded(listOf(reminder("itv", "itv", "2026-12-10")))
            ),
            today
        )
        assertTrue(pending.failed)
        assertTrue(pending.reminders.isEmpty())
    }

    @Test
    fun `la chapita suma las incidencias abiertas y los vencimientos que avisan`() {
        val count = pendingCount(
            setOf("furgo", "ibiza"),
            mapOf(
                "furgo" to OpenIncidents.Loaded(listOf(Incident(id = "a", type = "low_fuel"))),
                "ibiza" to OpenIncidents.Failed
            ),
            mapOf(
                "furgo" to VehicleReminders.Loaded(
                    listOf(reminder("seguro", "insurance", "2026-12-06"), reminder("lejos", "tax", "2027-06-01"))
                ),
                "ibiza" to VehicleReminders.Loaded(listOf(reminder("itv", "itv", "2027-01-08"))),
                "fuera" to VehicleReminders.Loaded(listOf(reminder("itv", "itv", "2026-12-10")))
            ),
            today
        )
        assertEquals(3, count)
    }

    private class RecordingReminders : ReminderRepository {
        val updated = mutableListOf<Reminder>()
        val deleted = mutableListOf<String>()
        override fun observe(vehicleId: String): Flow<List<Reminder>> = emptyFlow()
        override suspend fun create(vehicleId: String, reminder: Reminder) = Result.success(Unit)
        override suspend fun update(vehicleId: String, reminder: Reminder): Result<Unit> {
            updated += reminder
            return Result.success(Unit)
        }
        override suspend fun delete(vehicleId: String, reminderId: String): Result<Unit> {
            deleted += reminderId
            return Result.success(Unit)
        }
    }
}
