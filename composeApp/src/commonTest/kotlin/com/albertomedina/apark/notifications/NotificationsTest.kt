package com.albertomedina.apark.notifications

import com.albertomedina.apark.domain.notifications.NotificationSettings
import com.albertomedina.apark.domain.notifications.NotificationType
import com.albertomedina.apark.domain.notifications.appLanguageOf
import com.albertomedina.apark.domain.usecase.RegisterDeviceUseCase
import com.albertomedina.apark.domain.usecase.RegisterDeviceUseCase.Companion.REFRESH_MS
import com.albertomedina.apark.domain.usecase.RegisterDeviceUseCase.Companion.needsRegistration
import com.albertomedina.apark.domain.usecase.RegisterDeviceUseCase.Companion.registrationKey
import com.albertomedina.apark.utils.PendingVehicleOpen
import com.albertomedina.apark.utils.VehicleOpen
import com.albertomedina.apark.utils.VehicleOpenTarget
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Las piezas de la spec 033 que deciden algo en la app, sin Firebase. */
class NotificationsTest {

    @AfterTest
    fun reset() = PendingVehicleOpen.handled()

    @Test
    fun `una cuenta sin ajustes lo recibe todo y no tiene nada silenciado`() {
        val settings = NotificationSettings()
        NotificationType.entries.forEach { assertTrue(settings.isEnabled(it)) }
        assertFalse(settings.isMuted("v1"))
    }

    @Test
    fun `apagar un tipo no apaga los demas`() {
        val settings = NotificationSettings(disabled = setOf(NotificationType.PARKING), mutedVehicles = setOf("v1"))
        assertFalse(settings.isEnabled(NotificationType.PARKING))
        assertTrue(settings.isEnabled(NotificationType.DUE_DATES))
        assertTrue(settings.isEnabled(NotificationType.REGULATED))
        assertTrue(settings.isMuted("v1"))
        assertFalse(settings.isMuted("v2"))
    }

    @Test
    fun `las claves son las que lee el servidor`() {
        assertEquals(
            listOf("parking", "regulated", "incidentOpened", "incidentResolved", "dueDates"),
            NotificationType.entries.map { it.key }
        )
    }

    @Test
    fun `el idioma del movil se queda en los tres de la app`() {
        assertEquals("en", appLanguageOf("en-GB"))
        assertEquals("fr", appLanguageOf("FR"))
        assertEquals("es", appLanguageOf("es-ES"))
        assertEquals("es", appLanguageOf("de"))
        assertEquals("es", appLanguageOf(null))
    }

    @Test
    fun `sin destino o con uno desconocido el aviso lleva al mapa`() {
        assertEquals(VehicleOpenTarget.MAP, VehicleOpenTarget.fromCode(null))
        assertEquals(VehicleOpenTarget.MAP, VehicleOpenTarget.fromCode("map"))
        assertEquals(VehicleOpenTarget.MAP, VehicleOpenTarget.fromCode("otro"))
        assertEquals(VehicleOpenTarget.DETAIL, VehicleOpenTarget.fromCode("detail"))
    }

    @Test
    fun `abrir desde un aviso guarda vehiculo y destino hasta que se atiende`() {
        PendingVehicleOpen.open("v1", "detail")
        assertEquals(VehicleOpen("v1", VehicleOpenTarget.DETAIL), PendingVehicleOpen.request.value)
        PendingVehicleOpen.handled()
        assertNull(PendingVehicleOpen.request.value)
    }

    @Test
    fun `un vehiculo vacio no se abre`() {
        PendingVehicleOpen.open("  ", "detail")
        assertNull(PendingVehicleOpen.request.value)
    }

    private val key = registrationKey("uid", "install", "token", "es")

    @Test
    fun `se registra la primera vez`() {
        assertTrue(needsRegistration(null, key, now = 1_000))
    }

    @Test
    fun `no se reescribe si nada cambio y es reciente`() {
        assertFalse(needsRegistration("$key|1000", key, now = 1_000 + REFRESH_MS - 1))
    }

    @Test
    fun `se reescribe pasada una semana para alejar su caducidad`() {
        assertTrue(needsRegistration("$key|1000", key, now = 1_000 + REFRESH_MS))
    }

    @Test
    fun `se reescribe si cambia la cuenta el token o el idioma`() {
        assertTrue(needsRegistration("$key|1000", registrationKey("otra", "install", "token", "es"), now = 1_001))
        assertTrue(needsRegistration("$key|1000", registrationKey("uid", "install", "nuevo", "es"), now = 1_001))
        assertTrue(needsRegistration("$key|1000", registrationKey("uid", "install", "token", "en"), now = 1_001))
    }

    @Test
    fun `una marca ilegible o del futuro se reescribe`() {
        assertTrue(needsRegistration("basura", key, now = 1_000))
        assertTrue(needsRegistration("$key|nada", key, now = 1_000))
        assertTrue(needsRegistration("$key|5000", key, now = 1_000))
    }

    @Test
    fun `la clave junta cuenta instalacion token e idioma`() {
        assertEquals("uid|install|token|es", RegisterDeviceUseCase.registrationKey("uid", "install", "token", "es"))
    }
}
