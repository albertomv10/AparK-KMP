package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

/**
 * Un campo de texto que guarda **su propio texto**. Es el que va dentro de una hoja inferior o de un
 * diálogo (spec 029, `docs/specs/029-text-fields-in-layers`).
 *
 * En iOS, Compose monta cada hoja y cada diálogo en una capa aparte. Un campo que lee su texto del
 * ViewModel espera a que cada tecla vaya y vuelva hasta esa capa, y el teclado de iOS —que manda
 * varias llamadas por tecla: la letra, el corrector, la predicción— alcanza a mandar la siguiente con
 * el campo aún en el texto anterior: letras descolocadas, otras perdidas, espacios de más. En una
 * pantalla completa el viaje es corto y no se nota, por eso allí sigue el `OutlinedTextField` de
 * siempre.
 *
 * **[initial] se lee solo al entrar en composición**; después manda el campo, y [onValueChange] avisa
 * de cada cambio, ya cortado y filtrado. Sirve porque las hojas y los diálogos salen de composición al
 * cerrarse: cada apertura empieza con el valor del ViewModel. No le pases un valor que esperes ver
 * cambiar desde fuera con el campo a la vista.
 *
 * [supportingText] recibe el texto del propio campo, para que el contador vaya al día.
 */
@Composable
fun DraftTextField(
    initial: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    maxLength: Int? = null,
    digitsOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    supportingText: @Composable ((text: String) -> Unit)? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var field by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    OutlinedTextField(
        value = field,
        onValueChange = { new ->
            val next = constrained(new, maxLength, digitsOnly)
            val changed = next.text != field.text
            field = next
            if (changed) onValueChange(next.text)
        },
        modifier = modifier,
        label = label,
        shape = AparkFieldDefaults.shape,
        colors = AparkFieldDefaults.colors(),
        supportingText = supportingText?.let { counter -> { counter(field.text) } },
        isError = isError,
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions
    )
}

/**
 * Lo que entra en el campo: sin lo que no sea cifra si [digitsOnly], y cortado en [maxLength]. La
 * selección que trae el teclado se conserva, recortada al largo final, para que escribir o borrar en
 * medio del texto no mande el cursor al final. La composición del teclado (el texto subrayado
 * mientras se elige una predicción) solo se conserva si el texto no ha cambiado.
 */
internal fun constrained(value: TextFieldValue, maxLength: Int?, digitsOnly: Boolean): TextFieldValue {
    val kept = if (digitsOnly) value.text.filter(Char::isDigit) else value.text
    val text = if (maxLength != null) kept.take(maxLength) else kept
    if (text == value.text) return value
    // Cada extremo de la selección pasa a contar solo lo que sobrevive antes de él.
    fun mapped(offset: Int): Int {
        val before = value.text.substring(0, offset.coerceIn(0, value.text.length))
        val survivors = if (digitsOnly) before.count(Char::isDigit) else before.length
        return survivors.coerceAtMost(text.length)
    }
    return TextFieldValue(text, TextRange(mapped(value.selection.start), mapped(value.selection.end)))
}
