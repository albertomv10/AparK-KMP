package com.albertomedina.apark.reminders

import com.albertomedina.apark.domain.model.VehicleType
import com.albertomedina.apark.domain.model.firstItvEstimate
import com.albertomedina.apark.domain.model.hasItvRules
import com.albertomedina.apark.domain.model.nextItvAfterInspection
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Los plazos de la ITV del RD 920/2017, art. 6 (spec 025). */
class ItvRulesTest {

    private val car = VehicleType.CAR
    private val moto = VehicleType.MOTORCYCLE
    private val registered = LocalDate(2020, 5, 14)

    @Test
    fun `solo los turismos y las motos tienen reglas`() {
        assertTrue(hasItvRules(car))
        assertTrue(hasItvRules(moto))
        assertFalse(hasItvRules(VehicleType.VAN))
        assertFalse(hasItvRules(VehicleType.MOTORHOME))
        assertFalse(hasItvRules(VehicleType.OTHER))
        assertFalse(hasItvRules(null))
        assertNull(firstItvEstimate(VehicleType.VAN, registered, LocalDate(2021, 1, 1)))
        assertNull(nextItvAfterInspection(VehicleType.VAN, registered, LocalDate(2024, 5, 1), null))
    }

    @Test
    fun `la primera de un turismo nuevo es a los 4 años`() {
        assertEquals(LocalDate(2024, 5, 14), firstItvEstimate(car, registered, LocalDate(2021, 1, 1)))
        // El mismo día que toca, todavía es esa.
        assertEquals(LocalDate(2024, 5, 14), firstItvEstimate(car, registered, LocalDate(2024, 5, 14)))
    }

    @Test
    fun `un turismo pasa cada 2 años hasta los 10 y luego cada año`() {
        // Pasadas a tiempo: 2024, 2026, 2028, 2030 (a los 10, ya anual), 2031…
        assertEquals(LocalDate(2026, 5, 14), firstItvEstimate(car, registered, LocalDate(2024, 5, 15)))
        assertEquals(LocalDate(2030, 5, 14), firstItvEstimate(car, registered, LocalDate(2028, 5, 15)))
        assertEquals(LocalDate(2031, 5, 14), firstItvEstimate(car, registered, LocalDate(2030, 5, 15)))
        assertEquals(LocalDate(2032, 5, 14), firstItvEstimate(car, registered, LocalDate(2031, 5, 15)))
    }

    @Test
    fun `una moto pasa cada 2 años después de los 4`() {
        assertEquals(LocalDate(2024, 5, 14), firstItvEstimate(moto, registered, LocalDate(2022, 1, 1)))
        assertEquals(LocalDate(2032, 5, 14), firstItvEstimate(moto, registered, LocalDate(2030, 5, 15)))
    }

    @Test
    fun `sin fecha de matriculación no hay propuesta`() {
        assertNull(firstItvEstimate(car, null, LocalDate(2026, 1, 1)))
        // Un turismo la necesita para saber si ya es anual; una moto no.
        assertNull(nextItvAfterInspection(car, null, LocalDate(2026, 1, 1), null))
        assertEquals(LocalDate(2028, 1, 1), nextItvAfterInspection(moto, null, LocalDate(2026, 1, 1), null))
    }

    @Test
    fun `la siguiente cuenta desde la inspección`() {
        // Pasada tarde, el 20 de junio de 2026 (8 años): bienal desde ese día.
        assertEquals(
            LocalDate(2028, 6, 20),
            nextItvAfterInspection(car, registered, LocalDate(2026, 6, 20), LocalDate(2026, 5, 14))
        )
        // A los 10 años ya es anual.
        assertEquals(
            LocalDate(2031, 5, 20),
            nextItvAfterInspection(car, registered, LocalDate(2030, 5, 20), LocalDate(2030, 5, 14))
        )
    }

    @Test
    fun `pasada en los 30 días antes cuenta desde la caducidad`() {
        val due = LocalDate(2026, 5, 14)
        assertEquals(LocalDate(2028, 5, 14), nextItvAfterInspection(car, registered, LocalDate(2026, 4, 14), due))
        assertEquals(LocalDate(2028, 5, 14), nextItvAfterInspection(car, registered, LocalDate(2026, 5, 14), due))
        // Con 31 días de adelanto, ya no.
        assertEquals(LocalDate(2028, 4, 13), nextItvAfterInspection(car, registered, LocalDate(2026, 4, 13), due))
    }

    @Test
    fun `matriculado un 29 de febrero vence el 28 cuando el año no es bisiesto`() {
        val leap = LocalDate(2020, 2, 29)
        assertEquals(LocalDate(2024, 2, 29), firstItvEstimate(car, leap, LocalDate(2021, 1, 1)))
        assertEquals(LocalDate(2026, 2, 28), nextItvAfterInspection(car, leap, LocalDate(2024, 2, 29), null))
    }
}
