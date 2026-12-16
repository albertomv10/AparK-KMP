package com.albertomedina.apark.presentation.splash

/** Adónde lleva el arranque (spec 031). */
enum class StartDestination { Home, Welcome, Entry }

/**
 * Con sesión y el email verificado, a la app. Si no, al carrusel la primera vez en este móvil, y a la
 * entrada las demás. Una sesión con el email sin verificar también va a la entrada: desde «Ya tengo
 * cuenta», iniciar sesión la lleva a verificarlo, como antes.
 */
fun startDestination(loggedIn: Boolean, emailVerified: Boolean, welcomeSeen: Boolean): StartDestination = when {
    loggedIn && emailVerified -> StartDestination.Home
    welcomeSeen -> StartDestination.Entry
    else -> StartDestination.Welcome
}
