package com.albertomedina.apark.vehicles

import com.albertomedina.apark.domain.model.Incident
import com.albertomedina.apark.domain.model.Pending
import com.albertomedina.apark.domain.model.PendingIncident
import com.albertomedina.apark.domain.model.PendingItem
import com.albertomedina.apark.domain.model.PendingReminder
import com.albertomedina.apark.domain.model.Reminder
import com.albertomedina.apark.domain.model.groupPending
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PendingGroupTest {

    private fun due(vehicle: String, id: String, daysLeft: Int) = PendingReminder(
        vehicleId = vehicle,
        vehicleName = vehicle.uppercase(),
        reminder = Reminder(id = id, kind = "itv", dueDate = "2026-12-20"),
        daysLeft = daysLeft
    )

    private fun open(vehicle: String, id: String) =
        PendingIncident(vehicle, vehicle.uppercase(), Incident(id = id, type = "low_fuel"))

    // Como llega de `pendingOf`: los vencimientos por días que faltan, y las incidencias por fecha.
    private fun pending(reminders: List<PendingReminder>, incidents: List<PendingIncident>) =
        Pending(reminders = reminders, incidents = incidents, complete = true, failed = false)

    @Test
    fun theVehicleWithTheMostUrgentThingGoesFirst() {
        val groups = groupPending(
            pending(
                reminders = listOf(due("ibiza", "seguro", -3), due("furgo", "itv", 12)),
                incidents = listOf(open("furgo", "adblue"), open("ibiza", "gasolina"))
            )
        )
        assertEquals(listOf("ibiza", "furgo"), groups.map { it.vehicleId })
        assertEquals("IBIZA", groups.first().vehicleName)
    }

    @Test
    fun insideAGroupDueDatesComeBeforeIncidents() {
        val group = groupPending(
            pending(reminders = listOf(due("ibiza", "itv", 5)), incidents = listOf(open("ibiza", "gasolina")))
        ).single()
        assertTrue(group.shown[0] is PendingItem.Due)
        assertTrue(group.shown[1] is PendingItem.Open)
    }

    @Test
    fun atMostThreeAreShownAndTheRestAreCounted() {
        val group = groupPending(
            pending(
                reminders = listOf(due("ibiza", "seguro", -3), due("ibiza", "itv", 12)),
                incidents = listOf(open("ibiza", "gasolina"), open("ibiza", "golpe"))
            )
        ).single()
        assertEquals(4, group.total)
        assertEquals(3, group.shown.size)
        assertEquals(1, group.more)
    }

    @Test
    fun withNothingPendingThereAreNoGroups() {
        assertTrue(groupPending(pending(emptyList(), emptyList())).isEmpty())
    }
}
