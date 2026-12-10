package com.albertomedina.apark.maintenance

import com.albertomedina.apark.domain.model.KnownKm
import com.albertomedina.apark.domain.model.MaintenanceRecord
import com.albertomedina.apark.domain.model.MaintenanceType
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.ReminderKind
import com.albertomedina.apark.presentation.maintenance.MaintenanceForm
import com.albertomedina.apark.presentation.reminders.DoneForm
import com.albertomedina.apark.domain.model.latestKm
import com.albertomedina.apark.domain.model.parseEuroCents
import com.albertomedina.apark.domain.model.sortedNewestFirst
import com.albertomedina.apark.domain.repository.MaintenanceRepository
import com.albertomedina.apark.domain.usecase.RestoreMaintenanceUseCase
import com.albertomedina.apark.domain.usecase.SaveMaintenanceUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** El historial de mantenimiento (spec 027): el dominio, sin pantalla ni Firestore. */
class MaintenanceTest {

    private fun record(id: String, date: String, km: Int? = null, createdAt: Long = 0L, type: String = "service") =
        MaintenanceRecord(id = id, type = type, date = date, km = km, createdAt = createdAt)

    @Test
    fun `un tipo desconocido se ve como otro`() {
        assertEquals(MaintenanceType.TYRES, MaintenanceType.fromCode("tyres"))
        assertEquals(MaintenanceType.CUSTOM, MaintenanceType.fromCode("wash"))
        assertEquals(MaintenanceType.CUSTOM, MaintenanceType.fromCode(""))
    }

    @Test
    fun `solo la ITV y la revision van al historial al hacerse`() {
        assertEquals(MaintenanceType.ITV, MaintenanceType.forReminder(ReminderKind.ITV))
        assertEquals(MaintenanceType.SERVICE, MaintenanceType.forReminder(ReminderKind.SERVICE))
        assertNull(MaintenanceType.forReminder(ReminderKind.INSURANCE))
        assertNull(MaintenanceType.forReminder(ReminderKind.TAX))
        assertNull(MaintenanceType.forReminder(ReminderKind.CUSTOM))
    }

    @Test
    fun `la mas reciente primero y en el mismo dia la ultima apuntada`() {
        val sorted = listOf(
            record("a", "2025-05-01"),
            record("b", "2026-03-12", createdAt = 1),
            record("c", "2026-03-12", createdAt = 2),
            record("d", "2024-12-31")
        ).sortedNewestFirst()
        assertEquals(listOf("c", "b", "a", "d"), sorted.map { it.id })
    }

    @Test
    fun `los ultimos kilometros son los de la mas reciente que los tenga`() {
        val records = listOf(
            record("a", "2025-05-01", km = 70000),
            record("b", "2026-03-12", km = 85000),
            record("c", "2026-06-01")
        )
        assertEquals(KnownKm(85000, LocalDate(2026, 3, 12)), records.latestKm())
        assertNull(listOf(record("x", "2026-01-01")).latestKm())
        assertNull(emptyList<MaintenanceRecord>().latestKm())
    }

    @Test
    fun `el coste se escribe con coma o con punto`() {
        assertEquals(12000, parseEuroCents("120"))
        assertEquals(12050, parseEuroCents("120,5"))
        assertEquals(12050, parseEuroCents("120.50"))
        assertEquals(12345, parseEuroCents(" 123,45 € "))
        assertEquals(0, parseEuroCents("0"))
    }

    @Test
    fun `el coste admite separadores de miles`() {
        assertEquals(123456, parseEuroCents("1.234,56"))
        assertEquals(123456, parseEuroCents("1,234.56"))
        assertEquals(123400, parseEuroCents("1.234"))
    }

    @Test
    fun `el coste no admite letras ni tres decimales sueltos ni pasarse`() {
        assertNull(parseEuroCents(""))
        assertNull(parseEuroCents("abc"))
        assertNull(parseEuroCents("12,3456"))
        assertNull(parseEuroCents("-5"))
        assertNull(parseEuroCents("120,"))
        assertEquals(9999999, parseEuroCents("99999,99"))
        assertNull(parseEuroCents("100000"))
    }

    @Test
    fun `al guardar se limpia lo que las reglas no admiten`() = runTest {
        val repository = RecordingMaintenance()
        val save = SaveMaintenanceUseCase(repository)
        save(
            "coche",
            MaintenanceRecord(
                type = "oil", title = "No va", date = "2026-11-02", km = 3_000_000, costCents = 5000,
                workshop = "  " + "x".repeat(70), note = " nota "
            ),
            isNew = true
        )
        val saved = repository.created.single()
        assertEquals("", saved.title)
        assertNull(saved.km)
        assertEquals(5000, saved.costCents)
        assertEquals(MaintenanceRecord.WORKSHOP_MAX_LENGTH, saved.workshop.length)
        assertEquals("nota", saved.note)
    }

    @Test
    fun `una otra conserva su nombre recortado`() = runTest {
        val repository = RecordingMaintenance()
        SaveMaintenanceUseCase(repository)(
            "coche",
            MaintenanceRecord(type = "custom", title = "  Escobillas  ", date = "2026-11-02"),
            isNew = false
        )
        assertEquals("Escobillas", repository.updated.single().title)
    }

    @Test
    fun `deshacer conserva el autor si sigue siendo miembro y si no lo deja vacio`() = runTest {
        val repository = RecordingMaintenance()
        val restore = RestoreMaintenanceUseCase(repository)
        val byEdu = MaintenanceRecord(id = "r1", type = "oil", date = "2026-11-02", createdBy = "edu")
        restore("coche", byEdu, memberIds = setOf("alberto", "edu"))
        restore("coche", byEdu, memberIds = setOf("alberto"))
        assertEquals(listOf("edu", ""), repository.created.map { it.createdBy })
        assertEquals(listOf("r1", "r1"), repository.created.map { it.id })
    }

    @Test
    fun `la casilla del historial sale marcada en la ITV y la revision y no en el resto`() {
        fun done(kind: String) = DoneForm(Reminder(id = kind, kind = kind, dueDate = "2027-03-03"), LocalDate(2027, 3, 1), null, false)
        assertTrue(done("itv").addToHistory)
        assertEquals(MaintenanceType.ITV, done("itv").historyType)
        assertTrue(done("service").addToHistory)
        assertFalse(done("insurance").addToHistory)
        assertNull(done("tax").historyType)
        assertNull(done("custom").historyType)
    }

    @Test
    fun `el formulario no deja guardar sin tipo ni con un coste mal escrito`() {
        val day = LocalDate(2026, 11, 2)
        assertFalse(MaintenanceForm(date = day).canSubmit)
        assertTrue(MaintenanceForm(type = MaintenanceType.OIL, date = day).canSubmit)
        assertFalse(MaintenanceForm(type = MaintenanceType.CUSTOM, date = day).canSubmit)
        val badCost = MaintenanceForm(type = MaintenanceType.OIL, date = day, cost = "12,3456")
        assertTrue(badCost.costInvalid)
        assertFalse(badCost.canSubmit)
        val record = MaintenanceForm(type = MaintenanceType.OIL, date = day, km = "85000", cost = "120,5").toRecord("edu")
        assertEquals(12050, record?.costCents)
        assertEquals(85000, record?.km)
        assertEquals("2026-11-02", record?.date)
        assertEquals("edu", record?.createdBy)
    }
}

private class RecordingMaintenance : MaintenanceRepository {
    val created = mutableListOf<MaintenanceRecord>()
    val updated = mutableListOf<MaintenanceRecord>()

    override fun observe(vehicleId: String): Flow<List<MaintenanceRecord>> = emptyFlow()

    override suspend fun create(vehicleId: String, record: MaintenanceRecord): Result<Unit> {
        created += record
        return Result.success(Unit)
    }

    override suspend fun update(vehicleId: String, record: MaintenanceRecord): Result<Unit> {
        updated += record
        return Result.success(Unit)
    }

    override suspend fun delete(vehicleId: String, recordId: String): Result<Unit> = Result.success(Unit)
}
