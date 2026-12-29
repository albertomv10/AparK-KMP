package com.albertomedina.apark.home

import com.albertomedina.apark.domain.model.Vehicle
import com.albertomedina.apark.presentation.home.MapSelection
import com.albertomedina.apark.presentation.home.vehicleToOpen
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val ME = "yo"

class MapSelectionTest {

    private fun vehicle(id: String, parkedBy: String? = null, at: Long = 0L) = Vehicle(
        id = id,
        lastLocation = parkedBy?.let { Vehicle.LocationModel(timestamp = at, user = Vehicle.ParkedBy(uid = it)) }
    )

    private val vehicles = listOf(
        vehicle("tiguan", parkedBy = "otra", at = 900),
        vehicle("ibiza", parkedBy = ME, at = 100),
        vehicle("moto", parkedBy = ME, at = 500),
        vehicle("furgoneta")
    )

    private fun open(requested: String? = null, shown: String? = null, lastParked: String? = null) =
        vehicleToOpen(vehicles, requested, shown, lastParked, ME)

    @Test
    fun `manda el del aviso y luego el que se veía y luego el último aparcado`() {
        assertEquals("furgoneta", open(requested = "furgoneta", shown = "tiguan", lastParked = "ibiza"))
        assertEquals("tiguan", open(shown = "tiguan", lastParked = "ibiza"))
        assertEquals("ibiza", open(lastParked = "ibiza"))
    }

    @Test
    fun `sin nada apuntado sale el que aparqué yo más tarde`() {
        // El Tiguan se movió después, pero lo aparcó otra persona.
        assertEquals("moto", open())
    }

    @Test
    fun `el que ya no está en la lista no cuenta`() {
        assertEquals("ibiza", open(requested = "borrado", shown = "borrado", lastParked = "ibiza"))
        assertEquals("moto", open(lastParked = "borrado"))
    }

    @Test
    fun `si no he aparcado ninguno sale el primero`() {
        assertEquals("tiguan", vehicleToOpen(vehicles, null, null, null, "nadie"))
        assertNull(vehicleToOpen(emptyList(), "tiguan", null, null, ME))
    }

    private var time = 0L
    private val minute = 60_000L

    /** Lo que queda elegido tras [away] minutos en segundo plano, y si avisó de que había caducado. */
    private fun afterAway(away: Long, before: MapSelection.() -> Unit = {}) = runTest(UnconfinedTestDispatcher()) {
        val selection = MapSelection { time }
        var expired = 0
        selection.expired.onEach { expired++ }.launchIn(backgroundScope)
        selection.onAppShown()
        selection.show(ME, "tiguan")
        selection.onAppHidden()
        time += away * minute
        selection.before()
        selection.onAppShown()
        result = selection.shownTo(ME) to expired
    }

    private var result: Pair<String?, Int>? = null

    @Test
    fun `antes de media hora se sigue donde estaba`() {
        afterAway(29)
        assertEquals("tiguan" to 0, result)
    }

    @Test
    fun `a la media hora se olvida y avisa`() {
        afterAway(30)
        assertEquals(null to 1, result)
    }

    @Test
    fun `desde un aviso no caduca aunque hayan pasado horas`() {
        afterAway(300) { openedFromNotice(); show(ME, "moto") }
        assertEquals("moto" to 0, result)
    }

    @Test
    fun `abrir la app por primera vez no es volver`() = runTest(UnconfinedTestDispatcher()) {
        val selection = MapSelection { time }
        var expired = 0
        selection.expired.onEach { expired++ }.launchIn(backgroundScope)
        time = 1_000 * minute
        selection.onAppShown()
        assertEquals(0, expired)
    }

    @Test
    fun `otra cuenta no hereda lo que se estaba viendo`() {
        val selection = MapSelection { time }
        selection.show(ME, "tiguan")
        assertNull(selection.shownTo("otra"))
    }
}
