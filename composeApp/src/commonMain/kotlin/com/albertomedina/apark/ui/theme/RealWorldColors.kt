package com.albertomedina.apark.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Los colores de cosas de verdad, que no son del tema y no cambian en oscuro: la pintura de la
 * carrocería y la pegatina ambiental de la DGT. Viven aquí, con los del tema, para que en
 * `presentation` no haya ningún color escrito a mano (spec 031, criterio 2).
 */
object RealWorldColors {
    // La carrocería (spec 015).
    val bodyWhite = Color(0xFFFFFFFF)
    val bodyBlack = Color(0xFF1C1C1E)
    /** El negro con el que se tiñen los avatares (spec 036): algo más claro, para que se le vean las formas. */
    val bodyBlackPaint = Color(0xFF3E3F44)
    val bodyGrey = Color(0xFF8E8E93)
    val bodySilver = Color(0xFFC9CDD2)
    val bodyBlue = Color(0xFF1F5AA6)
    val bodyRed = Color(0xFFC62828)
    val bodyGreen = Color(0xFF2E7D32)
    val bodyYellow = Color(0xFFF6C700)
    val bodyOrange = Color(0xFFEF6C00)
    val bodyBrown = Color(0xFF6D4C41)
    val bodyPink = Color(0xFFFF48B6)
    val bodyPurple = Color(0xFFBD00FF)

    // La pegatina de la DGT.
    val labelZero = Color(0xFF1565C0)
    val labelEco = Color(0xFF00897B)
    val labelC = Color(0xFF2E7D32)
    val labelB = Color(0xFFF6C700)
}
