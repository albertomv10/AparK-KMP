package com.albertomedina.apark.splash

import com.albertomedina.apark.presentation.splash.StartDestination
import com.albertomedina.apark.presentation.splash.startDestination
import kotlin.test.Test
import kotlin.test.assertEquals

/** Adónde lleva el arranque (spec 031, criterios 16 y 17). */
class StartDestinationTest {

    @Test
    fun `con sesion y el email verificado va a la app haya visto o no el carrusel`() {
        assertEquals(StartDestination.Home, startDestination(loggedIn = true, emailVerified = true, welcomeSeen = false))
        assertEquals(StartDestination.Home, startDestination(loggedIn = true, emailVerified = true, welcomeSeen = true))
    }

    @Test
    fun `sin sesion y sin haberlo visto ensena el carrusel`() {
        assertEquals(StartDestination.Welcome, startDestination(loggedIn = false, emailVerified = false, welcomeSeen = false))
    }

    @Test
    fun `sin sesion y ya visto va a la entrada`() {
        assertEquals(StartDestination.Entry, startDestination(loggedIn = false, emailVerified = false, welcomeSeen = true))
    }

    @Test
    fun `con el email sin verificar no entra en la app`() {
        assertEquals(StartDestination.Entry, startDestination(loggedIn = true, emailVerified = false, welcomeSeen = true))
        assertEquals(StartDestination.Welcome, startDestination(loggedIn = true, emailVerified = false, welcomeSeen = false))
    }
}
