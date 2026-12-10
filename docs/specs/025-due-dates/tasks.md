# Tasks: los vencimientos de un vehículo

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md), aprobado en modo plan

## Reglas Firestore, índice y función
- [x] `match /reminders/{reminderId}`: crear, editar y borrar para cualquier miembro, con el id igual al tipo en los fijos
- [x] `registrationDateOk` en `vehicleDataOk` y `changedVehicleDataOk`
- [x] `fieldOverride` de grupo de colección sobre `reminders.dueDate` en `firestore.indexes.json`, junto a las dos TTL que ya existían en las dos bases: así quedan versionadas y un `deploy --force` no las borra
- [x] Tests en `tools/test/reminders.rules.test.ts`, y la fecha de matriculación en `vehicles.rules.test.ts`
- [x] La limpieza de `reminders` en `cleanupVehicleReferences` (`deleteVehicleSubcollection`, que también hace la de `incidents`), probada en el emulador
- [x] Desplegar reglas e índice a `apark-dev`

## Domain y Data
- [x] `kotlinx-datetime` declarado en el catálogo
- [x] `ItvRules.kt`: `itvFrequency`, `nextItvAfterInspection`, `firstItvEstimate`, con tests
- [x] `Reminder`, `ReminderKind`, `Vehicle.registrationDate` y `VehicleDetails.registrationDate`
- [x] `ReminderRepository` y `FirestoreReminderRepository`
- [x] Casos de uso: observar, uno y varios vehículos; guardar; hecho; borrar; restaurar; en Koin
- [x] `todayFlow`, `pendingOf` con vencimientos y `pendingCount`, con tests; y ya conectados en `VehiclesViewModel` y en la chapita (`PendingCountViewModel.pendingCount`)

## Presentation
- [x] `RemindersViewModel` y `RemindersSection` en el detalle
- [x] El formulario: tipo, nombre, fecha con `DatePickerDialog`, propuesta de ITV, kilómetros, nota
- [x] «Hecho», con la propuesta y «Sin siguiente»; «Deshacer» al marcar y al borrar
- [x] «Pendiente» y la chapita con los vencimientos
- [x] La fecha de matriculación en el formulario de datos y en el detalle
- [x] `dueText`, con plurales; textos en es, en y fr
- [x] La siembra: vencimientos relativos a hoy (uno que avisa, uno vencido, dos que no) y la matrícula del compartido

## Documentación
- [x] `DATA-MODEL.md`, `ROADMAP.md` y `AGENTS.md`
- [x] `CHANGELOG.md`

## Verificación
- [x] Tests de reglas y de la app; compilan las funciones, Android, iOS-Kotlin, los tests en iOS y Xcode
- [x] **(1)(2)(3)(4)** El detalle: orden, colores, añadir de cada tipo, los fijos que ya existen fuera de los chips, editar y borrar con «Deshacer»
- [x] **(5)** Como Edu, que no es el dueño: los vencimientos sí, la fecha de matriculación no — en los tests de reglas; en la interfaz, la fecha solo está en el formulario de datos, que es del dueño
- [x] **(6)(7)** «Hecho»: la propuesta, recalcularla al cambiar la fecha, «Deshacer», «Sin siguiente» en «Otro»
- [x] **(8)(9)** La propuesta de la ITV del «Coche de Alberto», igual que en los tests
- [x] **(10)(11)(12)** «Pendiente» y la chapita: lo que avisa y lo que no, y que cambian sin recargar
- [x] **(13)** Sin conexión, en Android: en modo avión el impuesto aparece al momento y la chapita sube; al volver la red llega al emulador
- [x] **(14)** Borrar un vehículo con vencimientos: la función los borra, en el emulador
- [ ] **(15)** Una versión anterior: no se rompe. Por construcción: `reminders` es una subcolección que no lee, y `registrationDate` un campo que su `Vehicle` ignora al leer y su `updateVehicle` no toca. Sin probar con un binario viejo
- [x] **(16)** iOS en español y claro; Android en inglés y oscuro
- [x] En el móvil, contra `apark-dev` — **Alberto**: funciona

## Cambios al probarla
- [x] `DateField` no abría el calendario en iOS: un campo de solo lectura no avisa del toque. Ahora lo recoge una capa encima
- [x] Crear un vencimiento sin kilómetros fallaba: gitlive escribía `dueKm: null`. `encodeDefaults = false`
- [x] En «Datos», «Fecha de matriculación» quedaba pegada a su valor: hueco entre columnas
- [x] Sin días futuros en la matriculación ni en «¿Cuándo se hizo?»; los kilómetros con separador de miles
