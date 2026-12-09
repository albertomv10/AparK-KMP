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
- [ ] `RemindersViewModel` y `RemindersSection` en el detalle
- [ ] El formulario: tipo, nombre, fecha con `DatePickerDialog`, propuesta de ITV, kilómetros, nota
- [ ] «Hecho», con la propuesta y «Sin siguiente»; «Deshacer» al marcar y al borrar
- [ ] «Pendiente» y la chapita con los vencimientos
- [ ] La fecha de matriculación en el formulario de datos y en el detalle
- [ ] `dueText`, con plurales; textos en es, en y fr
- [ ] La siembra

## Documentación
- [ ] `DATA-MODEL.md`, `ROADMAP.md` y `AGENTS.md`
- [ ] `CHANGELOG.md`

## Verificación
- [ ] Tests de reglas y de la app; compilan las funciones, Android, iOS-Kotlin, los tests en iOS y Xcode
- [ ] **(1)(2)(3)(4)** El detalle: orden, colores, añadir de cada tipo, los fijos que ya existen fuera de los chips, editar y borrar con «Deshacer»
- [ ] **(5)** Como Edu, que no es el dueño: los vencimientos sí, la fecha de matriculación no
- [ ] **(6)(7)** «Hecho»: la propuesta, recalcularla al cambiar la fecha, «Deshacer», «Sin siguiente» en «Otro»
- [ ] **(8)(9)** La propuesta de la ITV del «Coche de Alberto», igual que en los tests
- [ ] **(10)(11)(12)** «Pendiente» y la chapita: lo que avisa y lo que no, y que cambian sin recargar
- [ ] **(13)** Sin conexión, en Android
- [ ] **(14)** Borrar un vehículo con vencimientos: la función los borra
- [ ] **(15)** Una versión anterior: no se rompe (el vehículo con `registrationDate`)
- [ ] **(16)** iOS y Android; inglés y oscuro
- [ ] En el móvil, contra `apark-dev` — **Alberto**
