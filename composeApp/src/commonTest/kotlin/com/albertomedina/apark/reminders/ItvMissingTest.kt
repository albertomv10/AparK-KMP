package com.albertomedina.apark.reminders

import com.albertomedina.apark.presentation.reminders.ItvMissing
import com.albertomedina.apark.presentation.reminders.RemindersUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Qué dice el formulario de la ITV cuando no puede proponer la fecha (spec 026). */
class ItvMissingTest {

    private fun missing(type: String, registration: String) =
        RemindersUiState(vehicleType = type, registrationDate = registration).itvMissing

    @Test
    fun `sin tipo ni fecha faltan los dos`() {
        assertEquals(ItvMissing.TYPE_AND_REGISTRATION, missing("", ""))
    }

    @Test
    fun `sin tipo pero con fecha falta el tipo`() {
        assertEquals(ItvMissing.TYPE, missing("", "2019-05-10"))
    }

    @Test
    fun `un coche o una moto sin fecha piden la fecha`() {
        assertEquals(ItvMissing.REGISTRATION, missing("car", ""))
        assertEquals(ItvMissing.REGISTRATION, missing("motorcycle", ""))
    }

    @Test
    fun `un coche con fecha no pide nada`() {
        assertNull(missing("car", "2019-05-10"))
    }

    @Test
    fun `los tipos sin reglas de ITV no piden nada`() {
        assertNull(missing("van", ""))
        assertNull(missing("motorhome", ""))
        assertNull(missing("other", ""))
    }

    @Test
    fun `un tipo desconocido cuenta como otro y no pide nada`() {
        assertNull(missing("tractor", ""))
    }
}
