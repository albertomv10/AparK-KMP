package com.albertomedina.apark.presentation.components

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import apark.composeapp.generated.resources.Res
import apark.composeapp.generated.resources.close
import com.albertomedina.apark.ui.theme.AparKTheme
import com.albertomedina.apark.utils.SnackbarMessage
import com.albertomedina.apark.utils.sheetShrinksAboveKeyboard
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * La cabecera de una hoja del lienzo (spec 031): el título, el vehículo debajo y el botón de cerrar.
 * El título es un encabezado para el lector de pantalla.
 */
@Composable
fun SheetHeader(title: String, subtitle: String?, onClose: () -> Unit) {
    val c = AparKTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = AparKTheme.type.heading, color = c.textPrimary, modifier = Modifier.semantics { heading() })
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = AparKTheme.type.bodyS, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // El círculo dibujado, y no su zona táctil de 48, es lo que se alinea con el margen.
        RoundIconButton(Icons.Outlined.Close, stringResource(Res.string.close), onClose, Modifier.offset(x = 4.dp))
    }
}

/**
 * Lo que una hoja de formulario da a su contenido: cerrar el teclado, pasar al campo siguiente, y
 * cerrar la hoja con su animación.
 */
class FormSheetScope internal constructor(
    private val focusManager: FocusManager,
    private val hide: () -> Unit,
) {
    /** «Hecho» en el teclado: lo cierra. */
    val closeKeyboard = KeyboardActions(onDone = { focusManager.clearFocus() })

    /** «Siguiente» en el teclado: al campo de debajo. */
    val next = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) })

    fun clearFocus() = focusManager.clearFocus()

    /** Cierra la hoja bajándola, y después avisa a quien la abrió. */
    fun dismiss() = hide()
}

/**
 * La hoja de un formulario: [AparkSheet] con su cabecera, los márgenes del lienzo y lo que pedía cada
 * hoja por separado desde las specs 019 y 029.
 *
 * - **Los márgenes del teclado y de la barra del sistema los pone la hoja.** En iOS, mientras se
 *   escribe, deja de reservar el de abajo: allí el teclado encoge el diálogo en vez de llegar como
 *   margen, y el del indicador de inicio, tapado por el teclado, quedaba de hueco
 *   ([sheetShrinksAboveKeyboard]).
 * - **El teclado se cierra** tocando fuera de los campos o con «Hecho».
 * - Con [scrollable], la hoja entera se desplaza si no cabe. Sin él, quien la usa decide qué parte se
 *   desplaza, con `weight(1f, fill = false)`: un scroll dentro de otro se mide con altura infinita y
 *   Compose lanza una excepción.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AparkFormSheet(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.(FormSheetScope) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    // Algún campo tiene el foco, y por tanto el teclado está abierto.
    var editing by remember { mutableStateOf(false) }
    AparkSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        contentWindowInsets = {
            if (editing && sheetShrinksAboveKeyboard) WindowInsets.safeDrawing.only(WindowInsetsSides.Top)
            else BottomSheetDefaults.windowInsets
        }
    ) {
        // El de dentro de la hoja: es un diálogo, con su propia ventana y su propio foco.
        val focusManager = LocalFocusManager.current
        val scope = remember(focusManager) {
            FormSheetScope(focusManager) {
                coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismissRequest() }
            }
        }
        Column(
            Modifier
                .onFocusChanged { editing = it.hasFocus }
                .focusGroup()
                // Tocar fuera de un campo cierra el teclado. Los chips y los campos se quedan su toque.
                .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
                .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SheetHeader(title, subtitle, onClose = scope::dismiss)
            content(scope)
        }
    }
}

/** «12 / 40», a la derecha, debajo de un campo con límite. */
@Composable
fun FieldCounter(length: Int, max: Int) {
    Text("$length / $max", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
}

/**
 * El interruptor del lienzo: azul encendido, gris apagado, y el botón blanco del mismo tamaño en los
 * dos estados. Sin [onCheckedChange] solo se pinta: lo pulsa la fila que lo lleva.
 */
@Composable
fun AparkSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, enabled: Boolean = true) {
    val c = AparKTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        // Con contenido, Material dibuja el botón a 24 dp también apagado, como el del lienzo.
        thumbContent = {},
        colors = SwitchDefaults.colors(
            checkedThumbColor = c.onBrand,
            checkedTrackColor = c.brandFill,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = c.onBrand,
            uncheckedTrackColor = c.borderStrong,
            uncheckedBorderColor = Color.Transparent,
            disabledCheckedThumbColor = c.bgSurface,
            disabledCheckedTrackColor = c.bgSubtle,
            disabledUncheckedThumbColor = c.bgSurface,
            disabledUncheckedTrackColor = c.bgSubtle,
            disabledUncheckedBorderColor = Color.Transparent,
        )
    )
}

/**
 * El diálogo del sistema: el de Material con la superficie, el título y los botones del lienzo. La
 * acción va en negro —o en rojo si [destructive]— y cancelar, solo texto.
 *
 * Con [working], la acción se cambia por un indicador mientras la petición está en marcha.
 */
@Composable
fun AparkDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String? = null,
    onDismiss: () -> Unit = onDismissRequest,
    confirmEnabled: Boolean = true,
    destructive: Boolean = false,
    working: Boolean = false,
    text: (@Composable () -> Unit)? = null,
) {
    val c = AparKTheme.colors
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = c.bgSurface,
        titleContentColor = c.textPrimary,
        textContentColor = c.textSecondary,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, style = AparKTheme.type.heading) },
        text = text,
        confirmButton = {
            if (working) {
                CircularProgressIndicator(Modifier.padding(horizontal = 16.dp))
            } else {
                AparkButton(
                    text = confirmLabel,
                    onClick = onConfirm,
                    variant = if (destructive) AparkButtonVariant.Danger else AparkButtonVariant.Primary,
                    size = AparkButtonSize.Small,
                    enabled = confirmEnabled
                )
            }
        },
        dismissButton = dismissLabel?.let {
            {
                AparkButton(
                    text = it,
                    onClick = onDismiss,
                    variant = AparkButtonVariant.Ghost,
                    size = AparkButtonSize.Small
                )
            }
        }
    )
}

/**
 * El aviso del lienzo: el fondo de la acción principal con la acción del aviso en su azul, o el rojo
 * de peligro si [message] es un error. Va separado de los bordes y con el radio de un campo.
 */
@Composable
fun AparkSnackbar(data: SnackbarData, message: SnackbarMessage?, modifier: Modifier = Modifier) {
    val c = AparKTheme.colors
    val content = message?.contentColor() ?: c.onAction
    Snackbar(
        snackbarData = data,
        modifier = modifier.padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        containerColor = message?.backgroundColor() ?: c.action,
        contentColor = content,
        actionColor = if (message is SnackbarMessage.Error) content else c.snackAction,
        dismissActionContentColor = content
    )
}
