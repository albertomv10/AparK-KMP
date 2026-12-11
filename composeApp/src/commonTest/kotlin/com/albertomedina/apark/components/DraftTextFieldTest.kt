package com.albertomedina.apark.components

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.albertomedina.apark.presentation.components.constrained
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Lo que deja entrar `DraftTextField` (spec 029), y dónde deja el cursor. */
class DraftTextFieldTest {

    @Test
    fun sinTopeNiFiltroPasaTalCual() {
        val value = TextFieldValue("taller Paco", TextRange(3))
        assertSame(value, constrained(value, maxLength = null, digitsOnly = false))
    }

    @Test
    fun dentroDelTopePasaTalCual() {
        val value = TextFieldValue("abc", TextRange(3))
        assertSame(value, constrained(value, maxLength = 3, digitsOnly = false))
    }

    @Test
    fun elTopeCortaYRecortaLaSeleccion() {
        val result = constrained(TextFieldValue("abcdef", TextRange(6)), maxLength = 4, digitsOnly = false)
        assertEquals("abcd", result.text)
        assertEquals(TextRange(4), result.selection)
    }

    @Test
    fun soloCifrasQuitaLoDemas() {
        val result = constrained(TextFieldValue("85.000 km", TextRange(9)), maxLength = 7, digitsOnly = true)
        assertEquals("85000", result.text)
        assertEquals(TextRange(5), result.selection)
    }

    @Test
    fun unaLetraEnMedioDeLasCifrasNoMueveElCursor() {
        // "12|34" y se teclea una «a» tras el 2: el teclado deja "12a|34".
        val result = constrained(TextFieldValue("12a34", TextRange(3)), maxLength = null, digitsOnly = true)
        assertEquals("1234", result.text)
        assertEquals(TextRange(2), result.selection)
    }

    @Test
    fun pegarEnMedioConTopeDejaElCursorDentroDelTexto() {
        // "ab|cd" con tope 6, y se pega "XYZW" tras la b: "abXYZW|cd", que se corta en "abXYZW".
        val result = constrained(TextFieldValue("abXYZWcd", TextRange(6)), maxLength = 6, digitsOnly = false)
        assertEquals("abXYZW", result.text)
        assertEquals(TextRange(6), result.selection)
    }

    @Test
    fun borrarEnMedioConservaElCursor() {
        // Un borrado nunca pasa del tope, así que llega tal cual, con el cursor donde lo deja el teclado.
        val value = TextFieldValue("ac", TextRange(1))
        assertSame(value, constrained(value, maxLength = 5, digitsOnly = false))
    }

    @Test
    fun unaSeleccionSeRecortaPorLosDosExtremos() {
        val result = constrained(TextFieldValue("a1b2c3", TextRange(1, 5)), maxLength = null, digitsOnly = true)
        assertEquals("123", result.text)
        assertEquals(TextRange(0, 2), result.selection)
    }
}
