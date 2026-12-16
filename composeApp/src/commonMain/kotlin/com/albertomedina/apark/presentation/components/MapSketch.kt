package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate

/**
 * Unas calles dibujadas, como las del lienzo (spec 031): tres horizontales, tres verticales y dos
 * avenidas en curva, y si se quiere un parque. No es un mapa: es el fondo de la entrada y de las
 * escenas del carrusel, donde un mapa de verdad costaría mucho y no diría nada más.
 *
 * El dibujo está pensado para 390 × 500 y se escala para cubrir lo que mida, recortando lo que sobre,
 * como `preserveAspectRatio="xMidYMid slice"`.
 */
@Composable
fun MapSketch(street: Color, avenue: Color, modifier: Modifier = Modifier, park: Color? = null) {
    // Recortado a su caja: las calles se salen del dibujo a propósito, y sin esto pintaban encima de lo
    // que hubiera al lado.
    Canvas(modifier.clipToBounds()) {
        val scale = maxOf(size.width / WIDTH, size.height / HEIGHT)
        val dx = (size.width - WIDTH * scale) / 2
        val dy = (size.height - HEIGHT * scale) / 2
        fun p(x: Float, y: Float) = Offset(x * scale, y * scale)
        translate(dx, dy) {
            if (park != null) {
                drawRoundRect(park, topLeft = p(176f, 150f), size = Size(130f * scale, 96f * scale), cornerRadius = CornerRadius(14f * scale))
            }
            val streets = listOf(
                -10f to 90f to (400f to 70f), -10f to 210f to (400f to 236f), -10f to 380f to (400f to 356f),
                60f to -10f to (44f to 520f), 250f to -10f to (276f to 520f), 340f to -10f to (318f to 520f),
            )
            streets.forEach { (from, to) ->
                drawLine(street, p(from.first, from.second), p(to.first, to.second), 9f * scale, StrokeCap.Round)
            }
            drawPath(
                Path().apply {
                    moveTo(-20f * scale, 300f * scale)
                    cubicTo(120f * scale, 330f * scale, 240f * scale, 430f * scale, 410f * scale, 470f * scale)
                },
                avenue,
                style = Stroke(18f * scale, cap = StrokeCap.Round)
            )
            drawPath(
                Path().apply {
                    moveTo(150f * scale, -20f * scale)
                    cubicTo(160f * scale, 160f * scale, 130f * scale, 360f * scale, 170f * scale, 520f * scale)
                },
                avenue,
                style = Stroke(14f * scale, cap = StrokeCap.Round)
            )
        }
    }
}

private const val WIDTH = 390f
private const val HEIGHT = 500f
