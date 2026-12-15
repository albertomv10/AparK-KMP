package com.albertomedina.apark.theme

import androidx.compose.ui.graphics.Color
import com.albertomedina.apark.ui.theme.AparkColors
import com.albertomedina.apark.ui.theme.DarkAparkColors
import com.albertomedina.apark.ui.theme.LightAparkColors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * El criterio 5 de la spec 031: todo texto sobre su fondo, en los dos temas, da al menos 4,5:1 (WCAG
 * 2.1, AA). Se comprueban los pares que el diseño usa de verdad: un token suelto no tiene contraste,
 * lo tiene contra lo que va debajo.
 *
 * Seis colores del lienzo no pasaban y se ajustaron en `Tokens.kt`; si alguien los devuelve a su valor
 * original, esto falla y dice cuál.
 */
class ContrastTest {

    private fun AparkColors.textPairs(): List<Triple<String, Color, Color>> = buildList {
        fun pair(name: String, text: Color, background: Color) = add(Triple(name, text, background))
        for ((bgName, bg) in listOf("bgBase" to bgBase, "bgSurface" to bgSurface, "bgSubtle" to bgSubtle)) {
            pair("textPrimary/$bgName", textPrimary, bg)
            pair("textSecondary/$bgName", textSecondary, bg)
        }
        pair("textTertiary/bgBase", textTertiary, bgBase)
        pair("textTertiary/bgSurface", textTertiary, bgSurface)
        pair("onAction/action", onAction, action)
        pair("onBrand/brandFill", onBrand, brandFill)
        pair("brand/bgBase", brand, bgBase)
        pair("brand/bgSurface", brand, bgSurface)
        pair("brand/brandSoft", brand, brandSoft)
        pair("warnText/warnBg", warnText, warnBg)
        pair("onWarn/warn", onWarn, warn)
        pair("danger/bgSurface", danger, bgSurface)
        pair("danger/dangerBg", danger, dangerBg)
        pair("textInverse/danger", textInverse, danger)
        pair("snackAction/action", snackAction, action)
        persons.forEachIndexed { i, person -> pair("onPerson/person$i", onPerson, person) }
        pair("onPerson/personNeutral", onPerson, personNeutral)
    }

    @Test
    fun everyTextPairReachesAA_inLightTheme() = assertAllPass(LightAparkColors)

    @Test
    fun everyTextPairReachesAA_inDarkTheme() = assertAllPass(DarkAparkColors)

    private fun assertAllPass(colors: AparkColors) {
        val failing = colors.textPairs()
            .map { (name, text, bg) -> name to contrast(text, bg) }
            .filter { (_, ratio) -> ratio < 4.5 }
        assertTrue(
            failing.isEmpty(),
            "Por debajo de 4,5:1 (${if (colors.isDark) "oscuro" else "claro"}): " +
                failing.joinToString { (name, ratio) -> "$name ${(ratio * 100).toInt() / 100.0}" }
        )
    }

    @Test
    fun theRatioMatchesTheWcagReference() {
        // Negro sobre blanco es 21:1 por definición, y #767676 sobre blanco el gris más claro que pasa.
        assertTrue(contrast(Color.Black, Color.White) in 20.99..21.01)
        assertTrue(contrast(Color(0xFF767676), Color.White) in 4.5..4.6)
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double = if (v <= 0.03928f) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }
}
