package com.albertomedina.apark.components

import com.albertomedina.apark.presentation.components.GeoPoint
import com.albertomedina.apark.presentation.components.appleMapsUrl
import com.albertomedina.apark.presentation.components.geoUri
import com.albertomedina.apark.presentation.components.googleMapsAppUrl
import com.albertomedina.apark.presentation.components.wazeUrl
import kotlin.test.Test
import kotlin.test.assertEquals

class ExternalMapsTest {

    private val sol = GeoPoint(40.4169, -3.7035)

    @Test
    fun `geo pone un marcador con el nombre del vehículo`() {
        assertEquals("geo:0,0?q=40.416900,-3.703500(Coche%20de%20Pap%C3%A1)", geoUri(sol, "Coche de Papá"))
    }

    @Test
    fun `los paréntesis del nombre no cierran la etiqueta`() {
        assertEquals("geo:0,0?q=40.416900,-3.703500(Furgo%20%28vieja%29)", geoUri(sol, "Furgo (vieja)"))
    }

    @Test
    fun `sin nombre el marcador va solo`() {
        assertEquals("geo:0,0?q=40.416900,-3.703500", geoUri(sol, "  "))
    }

    @Test
    fun `cerca de Greenwich no sale notación científica`() {
        assertEquals("geo:0,0?q=39.986000,-0.000500", geoUri(GeoPoint(39.986, -0.0005), ""))
    }

    @Test
    fun `Apple Maps lleva el punto en ll y el nombre en q`() {
        assertEquals("https://maps.apple.com/?ll=40.416900,-3.703500&q=Coche%20de%20Pap%C3%A1", appleMapsUrl(sol, "Coche de Papá"))
    }

    @Test
    fun `Apple Maps sin nombre usa las coordenadas`() {
        assertEquals("https://maps.apple.com/?ll=40.416900,-3.703500&q=40.416900%2C-3.703500", appleMapsUrl(sol, ""))
    }

    @Test
    fun `Google Maps en iOS pone el marcador en las coordenadas`() {
        assertEquals("comgooglemaps://?q=40.416900,-3.703500&center=40.416900,-3.703500&zoom=17", googleMapsAppUrl(sol))
    }

    @Test
    fun `Waze enseña el punto sin empezar a navegar`() {
        assertEquals("waze://?ll=40.416900,-3.703500", wazeUrl(sol))
    }
}
