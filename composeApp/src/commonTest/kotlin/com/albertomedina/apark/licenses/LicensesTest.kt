package com.albertomedina.apark.licenses

import com.albertomedina.apark.presentation.licenses.parseLicenses
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Que el JSON real esté completo lo comprueba `./gradlew checkLicenses`; aquí, cómo se lee. */
class LicensesTest {
    private val json = """
        {
          "licenses": { "mit": {"name": "MIT License", "file": "mit.txt"}, "terms": {"name": "Condiciones", "url": "https://example.com"} },
          "projects": [
            {"name": "Uno", "license": "mit", "copyright": "Copyright Uno", "groups": ["com.uno"], "swift": ["uno-ios"]},
            {"name": "Dos", "license": "terms"},
            {"name": "Tres", "license": "desconocida"}
          ],
          "swiftNotShipped": ["cuatro"]
        }
    """

    @Test
    fun `cada proyecto encuentra su licencia`() {
        val licenses = parseLicenses(json)
        assertEquals(listOf("MIT License", "Condiciones", null), licenses.projects.map { licenses.licenseOf(it)?.name })
    }

    @Test
    fun `el copyright es opcional y el texto o la web tambien`() {
        val licenses = parseLicenses(json)
        assertEquals(listOf("Copyright Uno", "", ""), licenses.projects.map { it.copyright })
        assertNull(licenses.licenses.getValue("terms").file)
        assertNull(licenses.licenses.getValue("mit").url)
    }
}
