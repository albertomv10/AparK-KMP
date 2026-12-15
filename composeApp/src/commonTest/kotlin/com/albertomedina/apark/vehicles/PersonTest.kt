package com.albertomedina.apark.vehicles

import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.domain.model.initialOf
import com.albertomedina.apark.domain.model.parkerInitial
import com.albertomedina.apark.domain.model.parkerSlot
import com.albertomedina.apark.domain.model.personSlot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PersonTest {

    private val members = listOf("alberto", "edu", "lucia")

    @Test
    fun theSlotIsThePositionInTheGroup() {
        assertEquals(0, personSlot("alberto", members))
        assertEquals(2, personSlot("lucia", members))
    }

    @Test
    fun someoneWhoIsNoLongerAMemberHasNoSlot() {
        assertNull(personSlot("pablo", members))
        assertNull(personSlot("", members))
        assertNull(personSlot(null, members))
    }

    @Test
    fun theInitialComesFromTheNameAndIsUppercase() {
        assertEquals("E", initialOf("edu", "edu@ejemplo.com"))
        assertEquals("Á", initialOf("  álvaro", ""))
    }

    @Test
    fun withoutANameTheInitialComesFromTheEmail() {
        assertEquals("L", initialOf("", "lucia@ejemplo.com"))
        assertEquals("L", initialOf("   ", "lucia@ejemplo.com"))
    }

    @Test
    fun symbolsAreSkippedAndNothingLeavesAQuestionMark() {
        assertEquals("M", initialOf("«María»", ""))
        assertEquals("?", initialOf("", ""))
        assertEquals("?", initialOf("—", "@"))
    }

    @Test
    fun aVehicleKnowsWhoParkedIt() {
        val parked = Vehicle(
            memberIds = members,
            lastLocation = Vehicle.LocationModel(user = Vehicle.ParkedBy(uid = "edu", name = "Edu"))
        )
        assertEquals(1, parked.parkerSlot)
        assertEquals("E", parked.parkerInitial)

        val neverParked = Vehicle(memberIds = members)
        assertNull(neverParked.parkerSlot)
        assertNull(neverParked.parkerInitial)
    }
}
