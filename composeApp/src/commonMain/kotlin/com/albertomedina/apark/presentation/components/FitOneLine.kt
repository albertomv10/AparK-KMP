package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Encoge una línea de texto, de sp en sp, hasta que cabe. Si no cabe ni con [min], se corta con puntos
 * suspensivos.
 *
 * No es `TextAutoSize.StepBased`, el de Compose, porque **en iOS no encoge nunca**: con puntos suspensivos
 * pregunta si la línea se ha cortado (`isLineEllipsized`), y allí la respuesta es siempre que no. Lo que sí
 * dicen las dos plataformas, cada una a su manera, es que el texto se ha salido.
 */
data class FitOneLine(private val min: TextUnit, private val max: TextUnit) : TextAutoSize {

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        var size = max.value
        while (size > min.value && performLayout(constraints, text, size.sp).isCut()) size -= 1f
        return size.coerceAtLeast(min.value).sp
    }

    private fun TextLayoutResult.isCut() = hasVisualOverflow || isLineEllipsized(lineCount - 1)
}
