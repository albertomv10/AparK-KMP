# Design: Los campos de texto de hojas y diálogos, en iOS

- **Spec**: [spec.md](spec.md)

## Context

En iOS, escribiendo rápido, las letras se descolocan **solo en los campos que están dentro de una
hoja (`ModalBottomSheet`) o un diálogo**. Alberto lo acotó en su iPhone: falla en incidencias,
vencimientos, mantenimiento y el nombre de *Cuenta*; no falla en las pantallas completas (login,
registro, añadir vehículo, cambiar email).

En iOS, Compose monta cada hoja y cada diálogo en una **capa aparte**. Hoy el texto de esos campos va
al ViewModel y vuelve por la pantalla hasta la capa, y en ese viaje largo el teclado de iOS alcanza a
mandar la siguiente llamada con el campo aún en el texto anterior.

**El arreglo**: que el texto viva **en el campo**, dentro de su capa, y el ViewModel se entere de cada
cambio sin que el campo espere su vuelta.

## Las preguntas abiertas de la spec

1. **Estado local con `TextFieldValue`, no `TextFieldState`.**
   - La API nueva (`TextFieldState`) es la recomendada, pero en la versión que enlaza iOS (1.10.1) es la
     que tiene los fallos que arregla la 1.12: «`BasicTextField` change reporting now consistent with
     Android; `InputTransformation` internal state fixed». Cambiaríamos un fallo por otro posible.
   - El `OutlinedTextField` de siempre con un `TextFieldValue` en `remember` dentro de la capa es lo
     mismo que hacen las pantallas completas que funcionan, pero con un viaje todavía más corto.
2. **El ViewModel no cambia el texto con el formulario abierto**: comprobado en los cuatro.
   - Cambiar el tipo de incidencia (`withType`), la clase de vencimiento (`withKind`) o el tipo de
     intervención no toca el nombre, la nota ni los kilómetros.
   - Cada hoja y el diálogo salen de composición al cerrarse (`state.form?.let { … }`,
     `state.nameDialog?.let { … }`), así que lo que recuerda el campo empieza de cero en cada apertura:
     al editar, o al abrir el de mantenimiento desde «Hecho», trae el valor del ViewModel.
   - Por eso **el valor del ViewModel solo se lee al entrar el campo en composición**; después manda el
     campo. Queda escrito en el KDoc, para que nadie le pase un valor que espere ver cambiar desde fuera.
3. **Los topes y el filtro de cifras se aplican en el campo y siguen en el ViewModel.** En el campo,
   para que lo que se ve ya esté cortado (criterio 2); en el ViewModel, porque es quien guarda y no debe
   fiarse de la interfaz. Son la misma operación, así que repetirla no cambia nada.

## La pieza común

**`presentation/components/DraftTextField.kt`**:

```kotlin
/** Un campo de texto que guarda su propio texto. Para hojas y diálogos: ver la spec 029. */
@Composable
fun DraftTextField(
    initial: String,                       // se lee solo al entrar en composición
    onValueChange: (String) -> Unit,       // cada cambio, ya cortado y filtrado
    modifier: Modifier = Modifier,
    maxLength: Int? = null,
    digitsOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    supportingText: @Composable ((text: String) -> Unit)? = null,  // recibe el texto actual
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
)
```

- **Por dentro**: `var field by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }`.
  Envuelve un `OutlinedTextField(value = field, …)`.
- **Al cambiar**: aplica el filtro y el tope con una función pura, `constrained(new, maxLength,
  digitsOnly)`; guarda el resultado en `field`, y si el texto cambió llama a `onValueChange`.
- **El cursor**: se conserva la selección que trae el teclado, recortada al largo final, así que
  escribir o borrar en medio del texto no lo manda al final (criterio 5).
- **El contador**: `supportingText` recibe el texto del propio campo, no el del ViewModel, así que va
  al día aunque el ViewModel vaya un paso por detrás (criterio 2).
- **Guardar** lee del ViewModel, que se actualiza en el mismo `onValueChange`, antes de que se pueda
  pulsar «Guardar» (criterio 4).

## Dónde se usa (11 campos)

Cada `OutlinedTextField(value = form.x, onValueChange = { onEvent(XChanged(it)) }, …)` pasa a
`DraftTextField(initial = form.x, onValueChange = { onEvent(XChanged(it)) }, maxLength = …, …)`, con
los mismos parámetros:

- `incidents/IncidentsSection.kt`: el nombre y la nota;
- `reminders/RemindersSection.kt`: el nombre, los kilómetros (`digitsOnly`, 7) y la nota;
- `maintenance/MaintenanceSection.kt`: el nombre, los kilómetros, el coste (12; su error,
  `form.costInvalid`, sigue viniendo del ViewModel), el taller y la nota;
- `account/EditNameDialog.kt`: el nombre (40), con el error y `enabled` del ViewModel.

**Las pantallas completas no se tocan**, ni `DateField`, que no se escribe.

## Tests (`commonTest`)

En `components/DraftTextFieldTest.kt`, sobre la función pura `constrained`:
- sin tope ni filtro, el valor pasa tal cual, con su selección;
- el tope corta y recorta la selección;
- `digitsOnly` quita lo que no es cifra;
- pegar texto en medio con el tope deja el cursor dentro del texto final;
- borrar en medio conserva la posición del cursor.

## Documentación

- **La spec 029**, como Implementada al cerrar; este diseño en `design.md`, y `tasks.md`.
- **`AGENTS.md`**:
  - fuera la línea de *Known Incomplete* sobre escribir rápido en iOS;
  - un gotcha nuevo: un campo dentro de una hoja o un diálogo usa `DraftTextField`, con el porqué;
  - en el de Compose 1.12 y AGP 9, quitar «y su entrada de texto nativa» como salida al fallo.
- **`docs/ROADMAP.md`**, *Transversal*: la entrada de Compose deja de citar el fallo de escritura como
  motivo; la subida sigue aplazada por sus propias razones.
- **La spec 028**: una nota al principio de que el fallo de escritura resultó ser la spec 029, no
  Compose.
- **`CHANGELOG.md`**: fuera de *Known issues*; en *Fixed*, «En iOS, escribir rápido en las hojas y en
  el diálogo del nombre ya no descoloca letras».

## Commits (en `fix/text-fields-in-layers`, que ya lleva el de la spec 028)

1. **`docs:`** la spec 029, `design.md` y `tasks.md`.
2. **`fix:`** `DraftTextField`, sus tests y los 11 campos. **No se commitea hasta que Alberto lo
   pruebe** en su iPhone: es visual y de dispositivo.
3. **`docs:`** el cierre.
4. PR, con Squash and merge.

## Verificación

**Lo que compruebo yo:**
- `testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`;
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y `xcodebuild` en Debug.

**En el simulador de iOS y el emulador de Android, con los emuladores de Firebase** (el host en
`local.properties` y `Secrets.xcconfig` solo mientras pruebo):
- en cada hoja y en el diálogo, escribir, pegar y borrar; el contador sigue al texto;
- pegar más del tope corta en el tope; en los kilómetros no entran letras;
- editar un vencimiento y una intervención trae sus valores; abrir mantenimiento desde «Hecho» trae
  el tipo y la fecha;
- guardar justo después de teclear guarda lo último, comprobado por REST en el emulador;
- cambiar de tipo con texto escrito no lo pierde.

**Para Alberto**, en su iPhone contra `apark-dev`: escribir rápido en los 11 campos (criterio 1) y
escribir en medio de un texto (criterio 5; el simulador no deja mover el cursor con un toque).
