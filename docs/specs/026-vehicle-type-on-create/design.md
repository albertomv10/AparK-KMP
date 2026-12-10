# Design: Pedir el tipo al crear un vehículo

- **Spec**: [spec.md](spec.md)

## Contexto

La spec [spec](spec.md)
está aprobada, en la rama `feature/vehicle-type-on-create`, y aún no está commiteada.

**El problema:** la propuesta de la ITV (spec 025) necesita el tipo y la fecha de matriculación, y
crear un vehículo no pide ninguno de los dos.
- **El tipo** es el primer campo del formulario, pero es opcional.
- **La fecha** está plegada en «Más datos».
- **El formulario de la ITV** no dice nada cuando falta el tipo.

**Lo que dice el código:**
- **Crear y editar comparten un formulario:** `VehicleForm` (en `presentation/vehicleform/VehicleForm.kt`)
  con un reductor puro, `reduce` (en `VehicleFormState.kt`).
- **Hoy todos los chips se quitan** tocándolos otra vez (`toggle`), el tipo incluido.
- **`toSave()` devuelve `null` si falta el nombre,** y los dos ViewModel responden con `withNameError()`
  (`AddVehicleViewModel.save`, `EditVehicleViewModel.save`).
- **Al editar, «Más datos» ya viene abierto:** `showMore = true` en `EditVehicleViewModel.onVehicle`.
- **El aviso de la ITV** está en `RemindersSection.kt` (líneas 312-321) y solo sale si
  `state.itvHasRules` es cierto y falta la fecha. Sin tipo, `hasItvRules(null)` es falso, así que no
  sale nada.

No hay cambios de datos, de reglas ni de funciones.

## Las tres preguntas abiertas de la spec

1. **Editar un vehículo antiguo sin tipo:** se deja guardar sin tipo, como hoy. El tipo solo es
   obligatorio si el vehículo ya lo tenía al abrir la edición. Así, cambiar la matrícula de un coche
   antiguo no exige nada más, y un vehículo con tipo nunca lo pierde. Esto cierra el criterio 8, que
   deja de estar «a confirmar».
2. **Cómo se ve que es obligatorio:** con un texto bajo los chips, mientras no hay ninguno elegido:
   «Obligatorio: de él dependen las marcas que se sugieren y la propuesta de la ITV». El nombre
   tampoco lleva asterisco, y así se explica para qué sirve. Si se intenta guardar sin tipo, el mismo
   sitio pasa a «Elige el tipo de vehículo», en color de error y anunciado como error al lector de
   pantalla (`semantics { error(...) }`).
3. **La fecha de matriculación al editar:** sube igual que al crear, debajo de la matrícula. Un solo
   formulario con una sola disposición; al editar no cambia nada que se vea, salvo el orden.

## El formulario (`presentation/vehicleform`)

**`VehicleFormState`** gana dos campos:
- `typeRequired: Boolean = true`;
- `typeError: Boolean = false`.

`AddVehicleViewModel` usa el valor por defecto. `EditVehicleViewModel.onVehicle` pasa
`typeRequired = vehicle.type.isNotBlank()`.

**`reduce`:**
- `TypeSelected`: si `typeRequired`, tocar el que ya está elegido no lo quita. En los demás casos
  funciona como hoy. Elegir uno siempre quita `typeError`.
- El resto no cambia.

**Validar al guardar:**
- `toSave()` devuelve `null` también si `typeRequired` y el tipo está vacío.
- `withNameError()` se sustituye por `withErrors()`, que marca `nameError` si falta el nombre y
  `typeError` si falta el tipo. Así se marcan los dos a la vez (criterio 2).
- Los dos ViewModel llaman a `withErrors()`.

**`VehicleForm`:**
- **Bajo los chips del tipo:** el texto de obligatorio, o el error. Si el tipo no es obligatorio
  (un vehículo antiguo al editar), no hay texto.
- **El `DateField` de la matriculación** sale de `MoreDetails` y va justo después de la matrícula,
  con el mismo `supportingText` y el mismo `latest`.
- **El teclado:** la matrícula sigue con `ImeAction.Done`, porque la fecha se elige con el calendario
  y no se escribe.

## El aviso de la ITV (`presentation/reminders`)

**En `RemindersUiState`,** una propiedad pura `itvMissing: ItvMissing?`:
- `TYPE_AND_REGISTRATION`: sin tipo y sin fecha;
- `TYPE`: sin tipo, con fecha;
- `REGISTRATION`: coche o moto sin fecha (el caso de hoy);
- `null`: hay propuesta, o el tipo no tiene reglas de ITV (furgoneta, autocaravana, «Otro», o un
  código desconocido que llega como `OTHER`).

**En `RemindersSection`,** la condición de las líneas 316-319 pasa a `state.itvMissing` y elige el
texto:
- `reminders_itv_needs_registration` es el que ya existe;
- `reminders_itv_needs_type_and_registration`: «Pon el tipo y la fecha de matriculación en los datos
  del vehículo y te propondremos la de la ITV»;
- `reminders_itv_needs_type`: «Pon el tipo en los datos del vehículo y te propondremos la de la ITV».

Sigue saliendo solo al añadir una ITV, no al editarla.

## Textos (es · en · fr)

- `vehicle_form_type_required`;
- `vehicle_form_type_error`;
- `reminders_itv_needs_type`;
- `reminders_itv_needs_type_and_registration`.

Sin escapar apóstrofos en francés (se comprueba en el `.cvr`).

## Tests (`commonTest`)

**`VehicleFormTest`:**
- al crear, el tipo empieza vacío y es obligatorio;
- sin tipo no se guarda;
- sin nombre ni tipo, `withErrors()` marca los dos;
- elegir un tipo quita el error;
- si es obligatorio, tocar el elegido no lo quita;
- si no es obligatorio, sí lo quita;
- el test de «Al guardar se limpian…» pasa a llevar tipo.

**En el paquete `reminders`,** un test de `itvMissing` para los cuatro casos, la furgoneta y un código
desconocido.

## Documentación

- **La spec 026:**
  - el estado, Implementada;
  - el criterio 8 cerrado;
  - las preguntas abiertas, respondidas;
  - `design.md` (este plan) y `tasks.md`.
- **La spec 025:** en «Después de probarla», un enlace a la 026.
- **`AGENTS.md`:**
  - una línea en «App code»: el tipo es obligatorio al crear, pero las reglas no lo exigen, por la
    1.2.0;
  - `presentation.vehicleform` en la tabla de paquetes, si hace falta.
- **`docs/PROCESS.md`:** la regla de que la versión se sube dentro del PR de otro cambio, nunca en
  uno propio.
- **`CHANGELOG.md`.**

## La versión

La 1.3.0 (5) va **en este PR**, en un commit `chore:`, porque la 025 ya está en producción esperando
a distribuirse. Lleva:
- `app-version-name` y `app-version-code` en `gradle/libs.versions.toml`;
- lo que tocara la 1.2.0 en iOS, que se mira en el PR #59.

## Commits (en `feature/vehicle-type-on-create`)

1. **`docs:`** la spec, `design.md` y `tasks.md`.
2. **`feat:`** el formulario, el aviso de la ITV, los textos y los tests. **No se commitea hasta que
   lo pruebes.**
3. **`docs:`** el cierre: AGENTS, PROCESS, CHANGELOG y las specs.
4. **`chore:`** la versión 1.3.0 (5).
5. Después, el PR.

## Verificación

**Lo que compruebo yo:**
- `./gradlew :composeApp:testDebugUnitTest` y `:composeApp:compileTestKotlinIosSimulatorArm64`;
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y el `xcodebuild` de Debug.

**Con los emuladores sembrados, en el simulador de iOS y en el emulador de Android**
(`ANDROID_SERIAL=emulator-5554`):
1. **Crear sin tipo ni nombre:** se marcan los dos; elegir un tipo quita su error; tocarlo otra vez
   no lo quita.
2. **La fecha de matriculación** se ve bajo la matrícula sin abrir «Más datos», y ya no está dentro.
3. **Crear un coche con fecha:** al añadir la ITV, la fecha viene propuesta.
4. **Editar el «Coche de Alberto»,** que tiene tipo: no se puede dejar sin tipo. Para un vehículo sin
   tipo, se quita a mano por REST y se edita: se guarda sin elegir ninguno.
5. **El aviso de la ITV:** sin tipo ni fecha, sin tipo con fecha, coche sin fecha, y furgoneta sin
   aviso.
6. **Inglés, francés y tema oscuro:** capturas del formulario.

**Para Alberto:** probarlo en su móvil contra `apark-dev`. No hace falta desplegar nada.
