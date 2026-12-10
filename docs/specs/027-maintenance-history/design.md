# Design: El historial de mantenimiento de un vehículo

- **Spec**: [spec.md](spec.md) · aprobado en modo plan

## Contexto

La [spec 027](spec.md) está aprobada, en la rama `feature/maintenance-history`, y aún no está
commiteada. Es la 3.3 del roadmap: guardar **qué se hizo** a cada vehículo. Lo que **tocará** ya lo
guardan los vencimientos (spec 025).

**Decidido con Alberto:**
- **En la spec:**
  - los tipos, de una lista cerrada más «Otro»;
  - los kilómetros, el coste en euros, el taller y la nota, todos opcionales;
  - cualquier miembro edita y borra;
  - la ITV y la revisión, al hacerse, se ofrecen para el historial.
- **En el diseño:** el aviso de «Hecho» solo tiene un botón, que ocupa «Deshacer». Así que lo de
  apuntarlo en el historial va **en el diálogo de «Hecho»**, como una casilla. Esto cambia la letra
  del criterio 8.

**Lo que dijo el código.** Los vencimientos (spec 025) son el patrón, pieza por pieza:
- **Datos:** la subcolección y su escucha por vehículo, con `catchListenerFailure`.
- **Escritura:** `document()` + `set` lanzados sin esperar, con `encodeDefaults = false`.
- **Pantalla:**
  - una sección del detalle con su ViewModel (`RemindersSection` / `RemindersViewModel`);
  - el aviso con «Deshacer» a través de `showSnackbar`;
  - `DateField` y `dayText`.
- **Servidor:** la limpieza con `deleteVehicleSubcollection` en `functions/src/index.ts`.
- **Quién lo apuntó:** sale de `whoIs`, como en las incidencias, con los nombres de los miembros que
  el detalle ya carga.

## Las preguntas abiertas de la spec

1. **El detalle enseña las tres más recientes,** y debajo «Ver todo (N)» si hay más.
2. **El historial completo es una pantalla nueva,** `MaintenanceHistory(vehicleId)`, dentro de la
   pila de *Vehículos* y con la barra de pestañas, como el detalle. Es lo que
   [`NAVIGATION.md`](../../NAVIGATION.md) llama gestión ocasional, a dos toques.
3. **Los tipos:**
   - `service` (revisión), `oil` (cambio de aceite), `tyres` (neumáticos), `brakes` (frenos),
     `battery` (batería), `itv`, `repair` (reparación) y `custom` («Otro»);
   - los filtros y el aire acondicionado caben en «Otro», o en la revisión;
   - añadir un código es barato, porque `fromCode` lo admite.
4. **El último kilometraje conocido sale en «Datos»:**
   - «Kilómetros: 85.000 · el 12 mar 2026»;
   - viene de la intervención más reciente que los tenga, así que es gratis;
   - es lo que `DATA-MODEL.md` propone en lugar de guardar los kilómetros en el vehículo.
5. **Se lee la subcolección entera,** y se ordena en el móvil.
   - Por qué basta: un coche tiene unas pocas intervenciones al año.
   - Lo que ahorra: no hace falta índice, y el detalle y la pantalla completa hacen la misma consulta,
     que el SDK comparte.

## Datos

**`vehicles/{vehicleId}/maintenance/{recordId}`**, con un id automático:

| Campo | Qué es |
|---|---|
| `type` | uno de los 8 códigos |
| `title` | `""`, salvo en `custom`: de 1 a 40 |
| `date` | `AAAA-MM-DD`, como las fechas de la 025 |
| `km` | entero de 0 a 2.000.000; no está si no se pone |
| `costCents` | entero de 0 a 9.999.999 (99.999,99 €); no está si no se pone |
| `workshop` | `""` o hasta 60 |
| `note` | `""` o hasta 280 |
| `createdBy` | uid, o `""` |
| `createdAt`, `updatedAt` | hora del servidor |

- **El coste se guarda en céntimos, como entero.** Así no se pierde nada redondeando, ni en Kotlin
  ni en las reglas.
- **`createdBy` y «Deshacer» un borrado.** Deshacer recrea el documento con su id. Lo hace quien
  borró, que puede no ser quien lo apuntó.
  - Las reglas admiten como `createdBy` el uid de quien escribe, el de un miembro actual, o `""`.
  - La app manda el autor original si sigue siendo miembro, y `""` si no. Las dos cosas se ven
    igual: sin nombre (criterio 3).
- **En el dominio:**
  - `MaintenanceType` con `fromCode`: lo desconocido da `CUSTOM`, criterio 12;
  - `MaintenanceRecord`;
  - `latestKm(records)`;
  - `sortedNewestFirst`: por fecha, y a igualdad de fecha, por `createdAt`.

## Reglas (`firestore.rules`) y limpieza

**`match /maintenance/{recordId}`**, junto a `reminders`, con el mismo `isVehicleMember()`:
- **leer y borrar:** cualquier miembro;
- **crear:**
  - `keys().hasOnly` / `hasAll`, y cada campo validado como en la tabla;
  - `createdBy` válido según lo de arriba;
  - `createdAt` y `updatedAt` iguales a `request.time`;
- **editar:** `createdBy` y `createdAt` no cambian, y `updatedAt` es `request.time`.

**Tests, en `tools/test/maintenance.rules.test.ts`:**
- un miembro crea, edita y borra;
- quien no es miembro, **NO**;
- **NO** con:
  - un tipo desconocido;
  - un nombre en un tipo fijo, o un «Otro» sin nombre;
  - una fecha mal formada;
  - `km` o `costCents` negativos o por encima del límite, o decimales;
  - un taller de 61;
  - un campo de más;
  - cambiar `createdBy`;
  - un `createdBy` que no sea ni yo, ni un miembro, ni `""`.

**La función:** `cleanupVehicleReferences` añade
`deleteVehicleSubcollection(…, MAINTENANCE_COLLECTION)` al mismo `Promise.all` (criterio 11).

**Despliegue:** primero a `apark-dev`; a producción (`-P prod`) solo cuando me lo pidas, antes de
distribuir.

## Dominio y datos

- **El repositorio:** `MaintenanceRepository` y `FirestoreMaintenanceRepository`.
  - `observe(vehicleId)`, con `ServerTimestampBehavior.ESTIMATE`;
  - `create`, que hace `document()` + `set` con `encodeDefaults = false`;
  - `update`, con `FieldValue.delete` si `km` o el coste se quitan;
  - `restore(record)`, que recrea el documento con su id;
  - `delete`.
- **Los casos de uso,** en `MaintenanceUseCases.kt`:
  - Observe;
  - Save, que recorta el nombre, el taller y la nota, y quita el nombre si el tipo no es `custom`;
  - Delete;
  - Restore.
- **`FirestoreConstants.MAINTENANCE_COLLECTION`**, y el registro en `SharedModule.kt`.

## Interfaz

### La sección del detalle (`presentation/maintenance`)

`MaintenanceSection` y `MaintenanceViewModel`, iguales a la sección de vencimientos. La sección va
entre «Vencimientos» y «Datos».

**Cada fila:**
- el icono del tipo y el nombre;
- «12 mar 2026 · 85.000 km · 120,00 €», con solo lo que haya;
- el taller, en una segunda línea si lo hay;
- al tocarla, se abre una hoja con todo:
  - la nota;
  - «Apuntado por Edu», con `whoIs`;
  - los botones «Editar» y «Borrar».

**Sin ninguna intervención:** «Sin intervenciones» y el botón «Añadir intervención». Con más de tres,
«Ver todo (N)».

### El formulario

Una `ModalBottomSheet`, como la de los vencimientos:
- **el tipo:** los chips de los 8 tipos;
- **el nombre,** si es «Otro»;
- **la fecha:** un `DateField` con `latest = hoy`;
- **los kilómetros:** el teclado numérico;
- **el coste:**
  - el teclado decimal;
  - admite «120», «120,5» o «120.50»;
  - una función pura, `parseEuroCents`, lo convierte en céntimos;
- **el taller;**
- **la nota.**

Al editar, el tipo se puede cambiar.

### La pantalla completa

**`MaintenanceHistoryScreen`**, con `Destiny.MaintenanceHistory(vehicleId)`. Reutiliza el mismo
ViewModel, con la lista entera agrupada por año, y el mismo formulario y la misma hoja.
- Recibe los nombres de los miembros llamando a `getVehicleMembers`, como el detalle.
- Si deja de tener acceso, la escucha falla y lo dice.
- El detalle no se toca si se sale del historial.

### «Datos» del vehículo

Una fila más, «Kilómetros», con `latestKm` y su fecha. Solo sale si alguna intervención los tiene.
El detalle la recibe de la sección de mantenimiento a través del estado del ViewModel.

### Desde «Hecho» (cambia el criterio 8)

- **La casilla:** en el diálogo de «Hecho» de la **ITV y la revisión**, «Apuntarlo en el historial»,
  marcada por defecto.
  - Al confirmar, `RemindersViewModel` deja un evento `AddToHistory(type, date)`.
  - `VehicleDetailScreen` se lo pasa a `MaintenanceViewModel`, que abre el formulario con el tipo
    (`itv` o `service`) y la fecha de «Hecho» ya puestos.
  - «Deshacer» sigue en el aviso, como hasta ahora.
- **El seguro, el impuesto y «Otro»:** no tienen casilla (criterio 9).

### El coste en pantalla

`euroText(cents)`, en `components/DayText.kt` o en un `MoneyText.kt` nuevo:
- reutiliza `thousands_separator` y añade `decimal_separator` y `euro_format`;
- da «1.234,56 €» en español, «€1,234.56» en inglés y «1 234,56 €» en francés.

### Iconos

- revisión: `Build`;
- aceite: `OilBarrel`;
- neumáticos: `TireRepair`;
- frenos: `DiscFull`, o el más cercano;
- batería: `BatteryChargingFull`;
- ITV: `FactCheck`, como en los vencimientos;
- reparación: `CarRepair`;
- otro: `Handyman`.

### Textos nuevos (es · en · fr)

- la sección y la pantalla;
- los 8 tipos;
- los campos;
- «Ver todo (%d)»;
- «Apuntado por %s»;
- la casilla;
- «Kilómetros»;
- los avisos de borrado y de error;
- `decimal_separator` y `euro_format`.

## Tests (`commonTest`)

- `MaintenanceType.fromCode`;
- `sortedNewestFirst`;
- `latestKm`;
- `parseEuroCents`: enteros, coma, punto, un decimal, demasiados decimales, letras y el límite;
- `SaveMaintenanceUseCase`;
- el `createdBy` de «Deshacer»;
- el evento `AddToHistory` del `DoneForm`: sale para la ITV y la revisión, y no para el resto.

## Siembra (`tools/seed-emulators.ts`)

En el vehículo compartido, cuatro intervenciones a lo largo de dos años:
- con kilómetros, coste y taller;
- una de Edu;
- un «Otro».

Así se ven «Ver todo (4)», la agrupación por año y los kilómetros en «Datos».

## Documentación

- **La spec 027:**
  - el criterio 8, con la casilla;
  - las preguntas, cerradas;
  - `design.md` (este plan) y `tasks.md`.
- **`DATA-MODEL.md`:** el esquema real de `maintenance`, que sustituye al previsto (`date`, `km`,
  `costCents`).
- **`NAVIGATION.md`:** la pantalla del historial.
- **`ROADMAP.md`:** la 3.3, hecha.
- **`AGENTS.md`:**
  - la tabla de colecciones;
  - el paquete `presentation.maintenance`;
  - el coste en céntimos;
  - el `createdBy` de «Deshacer»;
  - la cuarta limpieza de la función.
- **`CHANGELOG.md`.**

## Commits (en `feature/maintenance-history`)

1. **`docs:`** la spec, `design.md` y `tasks.md`.
2. **`feat:`** las reglas, sus tests y la limpieza. Lo verifico yo.
3. **`feat:`** el dominio, los datos y sus tests. Lo verifico yo.
4. **`feat:`** la interfaz y la siembra. **No se commitea hasta que lo pruebes.**
5. **`docs:`** el cierre.
6. Después, el PR. La versión no se sube aquí: se decide en el PR.

## Verificación

**Lo que compruebo yo:**
- `npm --prefix tools run test:rules` y `typecheck`;
- `npm --prefix functions run build`;
- `testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`;
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y Xcode en Debug.

**Con los emuladores sembrados, en el simulador de iOS y en el emulador de Android**
(`ANDROID_SERIAL=emulator-5554`). El host de los emuladores se pone en `local.properties` y en
`Secrets.xcconfig` solo mientras pruebo, y se quita al acabar.
1. **El detalle:** tres intervenciones, «Ver todo (4)», y «Kilómetros» en «Datos».
2. **El historial completo:** agrupado por año. Al abrir una, se ve quién la apuntó.
3. **Añadir una de cada tipo:** el coste con coma y con punto, un «Otro» con nombre, y que no deje
   poner una fecha futura.
4. **Editar y borrar,** con «Deshacer», también una que apuntó Edu.
5. **«Hecho» en la ITV:** la casilla sale marcada, y el formulario se abre con el tipo y la fecha. En
   el seguro, no hay casilla.
6. **Sin conexión,** en Android: añadir una y que se vea al momento.
7. **Borrar el vehículo:** la función borra su historial.
8. **Inglés, francés y tema oscuro:** el formato del coste.

**Para Alberto:** en su móvil contra `apark-dev`, después de desplegar ahí las reglas y la función.
