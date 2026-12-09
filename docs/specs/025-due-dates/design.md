# Design: los vencimientos de un vehículo

- **Spec**: [spec.md](spec.md)
- **Estado**: Aprobado

## Contexto

La [spec](spec.md) está en la rama `feature/itv-reviews`.
La rama ya lleva un commit de `docs:` con las métricas de App Check de `FIREBASE.md`, que va en este
mismo PR.

**Lo que pide:**
- **Cada vehículo, sus vencimientos:** ITV, revisión, seguro, impuesto y «Otro» con nombre.
- **Cualquier miembro** los añade, edita, marca como hechos y borra.
- **Al marcar uno como hecho**, la app propone el siguiente. Para la ITV, según la DGT y la fecha de
  matriculación.
- **Avisa en «Pendiente» y en la chapita** a partir de 30 días antes del vencimiento.

**Decidido con Alberto en el diseño:**
- **La fecha de matriculación se guarda completa** (día, mes y año), no solo mes y año. Cambia el
  criterio 8 de la spec.
- **Solo turismos y motos reciben propuesta de ITV.** Las furgonetas, las autocaravanas y «otro» no:
  sus plazos dependen de la homologación de la ficha (M1 o N1), que la app no conoce.

**Lo que dijo el código:**
- Las incidencias (specs 019 y 020) son el patrón a seguir:
  - **una subcolección** por vehículo y **una escucha por vehículo**, que el SDK comparte entre
    pantallas (`ObserveOpenIncidentsUseCase`);
  - **`pendingOf`** une lo pendiente con la lista de vehículos (`domain/model/PendingIncidents.kt`);
  - **`PendingCountViewModel`** calcula la chapita;
  - **en el detalle,** la sección y su ViewModel propio (`IncidentsSection` e `IncidentsViewModel`);
  - **escribir con `document()` + `set`**, sin esperar;
  - **la limpieza** con `recursiveDelete` en `functions/src/index.ts`.
- **`kotlinx-datetime` 0.7.1 ya se usa** (`utils/TimeUtils.kt`), pero solo llega como dependencia de
  otra librería: la declaro en el catálogo.
- **`firestore.indexes.json` está vacío.**
- **No hay plurales en el proyecto** todavía.

## Las reglas de la ITV (RD 920/2017, art. 6, consolidado del 18/09/2024)

| Tipo en AparK | Categoría | Plazos |
|---|---|---|
| `car` | M1 de uso privado | exento hasta los 4 años; bienal de 4 a 10; anual a partir de 10 |
| `motorcycle` | «Resto L» | exenta hasta los 4 años; bienal después |
| `van`, `motorhome`, `other` | depende de la ficha | **sin propuesta** |

- **Los ciclomotores (L1e)** pasan la primera a los 3 años, pero la app no los distingue de las
  motos. Se queda la regla de la moto, y lo dejo escrito en el código.
- **Los plazos se cuentan** desde la fecha de primera matriculación.
- **La siguiente** es la fecha de la inspección favorable más la frecuencia que toca por la edad del
  vehículo en ese momento.
- **Si se pasa en los 30 días antes** de que caduque, se cuenta desde la fecha de caducidad, no desde
  la de la inspección.

**`domain/model/ItvRules.kt`**, funciones puras:
- **`itvFrequency(type, ageAtInspection)`**: devuelve 2 años, 1 año o nada.
- **`nextItvAfterInspection(type, registration, inspected, previousDue)`**: la siguiente fecha, con
  la regla de los 30 días.
- **`firstItvEstimate(type, registration, today)`**, para añadir la ITV por primera vez:
  - si aún no ha pasado ninguna, la matriculación más 4 años;
  - si ya ha pasado alguna, el siguiente vencimiento del calendario contando que siempre se pasó a
    tiempo.

  La app dice que es una propuesta.

**Tests,** en los bordes: 4 y 10 años justos, el 29 de febrero, la ventana de 30 días y los tipos sin
reglas.

## Datos

**Fechas sin hora: texto `AAAA-MM-DD`**, como `kotlinx.datetime.LocalDate.toString()`.
- **No dependen del huso horario:** el 3 de marzo es el 3 de marzo en cualquier móvil.
- **Se comparan como texto**, así que la consulta de la fase 4 (`dueDate <= X`) funciona igual.
- **Las reglas lo validan** con `matches('^[0-9]{4}-[0-9]{2}-[0-9]{2}$')`.

**`vehicles/{vehicleId}/reminders/{reminderId}`:**

| Campo | Qué es |
|---|---|
| `kind` | `itv` · `service` · `insurance` · `tax` · `custom` |
| `title` | `""`, salvo en `custom`: su nombre, de 1 a 40, como el `title` de las incidencias |
| `dueDate` | `AAAA-MM-DD` |
| `dueKm` | entero de 0 a 2.000.000, solo en `service`; no está si no se pone |
| `note` | `""` o hasta 280 |
| `lastDoneDate` | `""` o `AAAA-MM-DD` |
| `createdAt`, `updatedAt` | hora del servidor |

- **De cada tipo fijo, uno por vehículo:** el id del documento es el propio tipo, `reminders/itv`.
  Las reglas exigen que `reminderId == kind`, salvo en `custom`, que usa un id automático que no
  puede ser el de un tipo fijo. Así no hace falta ninguna consulta para comprobarlo.
- **No se guarda quién los escribe:** la spec no lo enseña, y así «Deshacer» un borrado lo puede
  hacer cualquier miembro, recreando el documento.

**En el vehículo:** `registrationDate: String = ""`, con el formato `AAAA-MM-DD`.
- `Vehicle`, `VehicleDetails` y `details()` lo incluyen.
- `createVehicle` y `updateVehicle` lo escriben.
- **Una versión vieja** lo ignora al leer, y al editar no lo toca.

**En el dominio:**
- `data class Reminder(id, kind: String, title, dueDate: String, dueKm: Int?, note, lastDoneDate)`;
- `ReminderKind.fromCode`, que da `CUSTOM` para lo desconocido, como las incidencias;
- `ReminderKind.FIXED`.

## Reglas (`firestore.rules`) e índice

- **`match /reminders/{reminderId}`**, con el mismo `isVehicleMember()` que las incidencias.
  - **Leer, crear, editar y borrar:** cualquier miembro.
  - **Crear:** `keys().hasOnly([...])`, con todos los campos validados, y `createdAt` y `updatedAt`
    iguales a `request.time`.
  - **Editar:** `kind` y `createdAt` no cambian; lo demás se valida igual, y `updatedAt` es
    `request.time`.
- **En el vehículo:**
  - `registrationDateOk(d)`: o `""`, o una fecha con el formato;
  - entra en `vehicleDataOk` y en `changedVehicleDataOk`, así que solo lo cambia el dueño.
- **`firestore.indexes.json`:** un `fieldOverride` de grupo de colección sobre `reminders.dueDate`.
  Es la «primera» que pedía el roadmap. No lo usa nada hasta la fase 4, pero crearlo es declarativo
  e inofensivo, y así esa fase no empieza esperando a que se construya.
- **Tests (`tools/test/reminders.rules.test.ts`):**
  - un miembro crea, edita, marca como hecho y borra;
  - el dueño también;
  - quien no es miembro, **NO**;
  - **NO** con: un tipo desconocido; un id distinto del tipo; un `custom` con id de tipo fijo; sin
    fecha; una fecha mal formada; un nombre de 41; una nota de 281; `dueKm` fuera de `service` o
    negativo; un campo de más; cambiar `kind`;
  - `registrationDate`: el dueño sí, y válida; un miembro, **NO**.
- **Despliegue:** reglas e índice a `apark-dev` antes de que lo pruebes; a producción (`-P prod`)
  solo cuando me lo pidas, antes de distribuir.

## Funciones

`cleanupVehicleReferences` añade una cuarta limpieza, `deleteVehicleReminders`, con
`recursiveDelete`, igual que `deleteVehicleIncidents`. Va con las otras tres en el mismo
`Promise.all` (criterio 14). Se compila y se prueba en el emulador.

## Dominio, datos y «Pendiente»

**`ReminderRepository` / `FirestoreReminderRepository`:**
- `observe(vehicleId)`: lee con `ServerTimestampBehavior.ESTIMATE`, y un vehículo sin acceso da una
  lista vacía;
- `save(vehicleId, reminder)`: `set` sobre `document(kind)` o sobre un id nuevo;
- `delete`;
- `restore`, que recrea el borrado, para «Deshacer».

**Casos de uso:**
- `ObserveRemindersUseCase`, uno por vehículo;
- `SaveReminderUseCase`: recorta el nombre y la nota, y quita `dueKm` si no es una revisión;
- `CompleteReminderUseCase(doneDate, nextDate?)`: con `nextDate`, hace un `update` de `dueDate` y
  `lastDoneDate`; sin ella, que solo vale en `custom`, borra el vencimiento;
- `DeleteReminderUseCase` y `RestoreReminderUseCase`.

**Varios vehículos a la vez:** `ObserveVehicleRemindersUseCase(vehicleIds, isSignedIn, onFailure)` es
calcado de `ObserveOpenIncidentsUseCase`: devuelve un `Map<String, VehicleReminders>`, con
`Loaded` y `Failed`, y cada escucha recoge su propio error.

**El día de hoy, que cambia sin que cambien los datos:**
- `utils/Today.kt` tiene `todayFlow(clock, timeZone)`, que emite la fecha local cada minuto, con
  `distinctUntilChanged`;
- comprobarlo cada minuto es barato, y así un vencimiento entra en «Pendiente» el día que toca,
  aunque el móvil haya estado dormido.

**«Pendiente» con los dos tipos:**
- `pendingOf(vehicles, open, reminders, today)` devuelve, además de las incidencias, `dueReminders`:
  los vencidos y los que vencen en 30 días o menos;
- **el orden:** primero los vencimientos, el más próximo arriba, y después las incidencias, la más
  reciente arriba. Los vencimientos tienen fecha límite, así que lo urgente va arriba;
- `complete` y `failed` tienen en cuenta las dos escuchas;
- la chapita, `pendingCount`, suma las incidencias abiertas y los vencimientos que avisan.

**Quién lo usa:**
- **`VehiclesViewModel` y `PendingCountViewModel`** abren las escuchas de vencimientos en el mismo
  `flatMapLatest` sobre los ids que las de incidencias, y las combinan con `todayFlow`.
- **`HomeViewModel`** no cambia: la tarjeta no enseña vencimientos.

**Tests:**
- `pendingOf`: el orden, el borde de los 30 días, uno vencido, uno de un vehículo que ya no está, y
  un fallo;
- `pendingCount`;
- `SaveReminderUseCase`;
- `CompleteReminderUseCase`.

## Interfaz

**El detalle, con `RemindersSection` y `RemindersViewModel`.** Van en el paquete nuevo
`presentation.reminders`, y siguen el patrón de `IncidentsSection` e `IncidentsViewModel`: un evento
`Started(vehicleId)`, y la sección pintada entre «Incidencias» y «Datos».
- **Cada fila:**
  - el icono del tipo;
  - el nombre;
  - «3 mar 2026 · Vence en 12 días», en el color de error si ya ha vencido y en el terciario si
    faltan 30 días o menos;
  - «Última: …» si se ha hecho alguna vez;
  - un menú con «Hecho», «Editar» y «Borrar».
- **Sin ninguno:** «Sin vencimientos» y el botón «Añadir vencimiento», como en «Incidencias».

**El formulario,** una `ModalBottomSheet` con la estructura que ya tiene la hoja de reportar:
- **el tipo:** chips con ITV, revisión, seguro, impuesto y otro, sin los fijos que ya existen;
- **el nombre,** si es «Otro»;
- **la fecha:** un campo que abre el `DatePickerDialog` de Material 3;
- **para la ITV,** si hay propuesta, la fecha viene ya escrita, con la línea «Propuesta según la
  fecha de matriculación; comprueba la de tu informe»;
- **los kilómetros,** solo en la revisión;
- **la nota.**

Al editar, el tipo no cambia.

**«Hecho», un diálogo:**
- «¿Cuándo se hizo?», hoy por defecto;
- «Siguiente», con la propuesta ya escrita: la ITV según la tabla de arriba, la revisión, el seguro
  y el impuesto un año después de la que tenía, y «Otro» en blanco, con la opción «Sin siguiente»;
- si se cambia la fecha de «Hecho», la propuesta se recalcula, salvo que ya se haya escrito otra a
  mano.

Al guardar, sale el aviso con «Deshacer», que vuelve a las fechas de antes. Borrar también lleva
«Deshacer», que recrea el documento.

**«Pendiente» (`PendingSection`):**
- **una fila por vencimiento:** el icono, el nombre, y «Coche de Alberto · Vence en 12 días»;
- al tocarla, se abre el detalle;
- **«Todo en orden»** solo si no hay ni incidencias ni vencimientos.

**Los datos del vehículo (`vehicleform`):**
- un campo «Fecha de matriculación» con `DatePickerDialog`, opcional, y la manera de borrarlo;
- `DataSection` del detalle la enseña.

**El texto relativo:** `dueText(dueDate, today)` es una función pura que da un estado: «Vence hoy»,
«Vence mañana», «Vence en N días», «Venció ayer» o «Venció hace N días». Los dos de N días son
`<plurals>` en es, en y fr. Las fechas se escriben con los `month_*` que ya existen.

**Los iconos de cada tipo:**
- ITV: `FactCheck`;
- revisión: `Build`;
- seguro: `Shield`;
- impuesto: `ReceiptLong`;
- otro: `Event`.

Si alguno no está en `material-icons-extended`, uso el más cercano.

**Textos nuevos, en es · en · fr:**
- la sección y su título;
- los cinco tipos;
- los campos del formulario y del diálogo;
- los textos relativos;
- «Última: %1$s»;
- la línea de la propuesta;
- el error al guardar;
- «Fecha de matriculación».

## Siembra (`tools/seed-emulators.ts`)

- **En el vehículo compartido:** una ITV que vence en 12 días, un seguro vencido hace 3, y un «Otro»
  a 6 meses, que no avisa.
- **En el «Coche de Alberto»:** una matriculación de hace 6 años, para ver la propuesta de la ITV, y
  ningún vencimiento.
- Los invariantes de la siembra comprueban los vencimientos igual que las reglas.

## Documentación

- **spec 025:** el criterio 8 pasa a fecha completa, y se anotan las dos decisiones; más
  `design.md` y `tasks.md`.
- **`DATA-MODEL.md`:**
  - el esquema real de `reminders`, que sustituye al previsto;
  - `registrationDate` como fecha completa;
  - las fechas en texto `AAAA-MM-DD`;
  - el índice.
- **`ROADMAP.md`:** la 3.2, hecha.
- **`AGENTS.md`:**
  - la tabla de colecciones;
  - los vencimientos en «Pendiente» y en la chapita;
  - las fechas en texto;
  - el id igual al tipo;
  - el `fieldOverride`;
  - la limpieza de la función.
- **`CHANGELOG.md`.**

## Commits (en `feature/itv-reviews`)

1. **`docs:`** la spec, `design.md` y `tasks.md`.
2. **`feat:`** las reglas, el índice, sus tests y la limpieza de la función. Lo verifico yo.
3. **`feat:`** el dominio y los datos: las reglas de la ITV, el repositorio, los casos de uso,
   `pendingOf` y sus tests. Lo verifico yo.
4. **`feat:`** la interfaz —el detalle, el formulario, «Hecho», «Pendiente», la chapita y la fecha de
   matriculación— y la siembra. **Sin commitear hasta que lo pruebes.**
5. **`docs:`** el cierre. Después, el PR.

## Verificación

**Tests:**
- `npm --prefix tools run test:rules` y `typecheck`, con el puerto 8080 libre;
- `npm --prefix functions run build`;
- `:composeApp:testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`;
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y Xcode en Debug.

**Emuladores sembrados, en el simulador de iOS y en el emulador de Android**
(`ANDROID_SERIAL=emulator-5554`):
1. **El detalle:** la sección «Vencimientos», ordenada, con los colores de vencido y próximo; añadir
   uno de cada tipo; y que los fijos desaparezcan de los chips cuando ya existen.
2. **La ITV del «Coche de Alberto»:** la propuesta sale de la matriculación y coincide con la de los
   tests.
3. **«Hecho»:** la propuesta; cambiar la fecha de «Hecho» y que se recalcule; «Deshacer»; y en
   «Otro», «Sin siguiente».
4. **Editar y borrar,** con «Deshacer».
5. **«Pendiente» y la chapita:** cuentan la ITV de 12 días y el seguro vencido, y no el de 6 meses.
   Al marcar uno como hecho, desaparece de los dos sitios.
6. **Como Edu, que no es el dueño:** puede con los vencimientos, pero no con la fecha de
   matriculación.
7. **Sin conexión** en Android: añadir uno y que se vea al momento.
8. **Borrar un vehículo con vencimientos:** la función los borra (REST como `Bearer owner`).
9. **Inglés y tema oscuro:** capturas.

**Para Alberto:** en su móvil contra `apark-dev`, después de desplegar ahí las reglas y el índice.
