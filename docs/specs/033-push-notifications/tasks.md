# Tasks: Notificaciones

- **Spec**: [spec.md](spec.md)
- **Design**: [design.md](design.md)

## Fase 1 — Servidor

- [x] `notificationPlan.ts`: `parkingNotice`, `recipients`, las fechas de los vencimientos, el idioma y los tokens muertos
- [x] `notificationText.ts`: los textos en es, en y fr, sin ubicación ni nota
- [x] `notifications.ts`: `notifyParking`, `notifyIncidentOpened`, `notifyIncidentResolved`, `notifyDueDates`, `claimDeviceToken` y `notificationLog`
- [x] `deleteAccount` borra también los `devices`
- [x] Reglas: `notifications` y `mutedVehicles` en `users`, `users/{uid}/devices` y `notificationLog`
- [x] Índices: los TTL de `devices` y `notificationLog`, y `devices.token` de grupo de colecciones
- [x] Tests: `tools/test/notifications.test.ts`, con los nombres comparados con los `strings.xml`, y las reglas en `users.rules.test.ts` (226 en verde)
- [x] Prueba en los emuladores con el *seed*: los seis avisos, «Deshacer», recolocar, apagar un tipo, silenciar, el token que cambia de cuenta y los vencimientos dos veces el mismo día
- [x] Desplegado en `apark-dev`: reglas, índices y funciones

## Fase 2 — La base en la app

- [ ] `domain/notifications`: `NotificationSettings`, `NotificationType` y `PushTokens` (`expect`/`actual`)
- [ ] `FirestoreNotificationRepository`: ajustes, silenciar, registrar y dar de baja el móvil
- [ ] Casos de uso, y `RegisterDeviceUseCase` desde `SessionViewModel`
- [ ] `SignOutUseCase` da de baja el móvil antes de cerrar la sesión
- [ ] `PendingVehicleOpen` con destino (`map` o `detail`), y `TabShell` que abre el detalle
- [ ] Android: `firebase-messaging`, `AparkMessagingService`, los tres canales, el icono y el *manifest*; `MainActivity` lee `target`
- [ ] iOS: `FirebaseMessaging`, el `AppDelegate`, el puente del token, `target` en el delegado, y `aps-environment` en los dos *entitlements*
- [ ] Alberto: *Push Notifications* en los dos App ID

## Fase 3 — La interfaz

- [ ] *Cuenta*: la sección «Notificaciones», con los cuatro interruptores y el aviso de permiso desactivado
- [ ] El detalle: la campana en la barra, con *snackbar* y «Deshacer»
- [ ] `TabShell`: el diálogo del permiso, una vez por instalación
- [ ] Los textos en es, en y fr

## Fase 4 — Verificación

- [ ] `testDebugUnitTest`, `compileTestKotlinIosSimulatorArm64`, `assembleDebug`, `compileKotlinIosSimulatorArm64` y `xcodebuild`
- [ ] En `apark-dev`, por el MCP: los `devices` al entrar y al salir, y los envíos en los logs
- [ ] Alberto, con dos cuentas y dos móviles: los seis avisos, tocarlos, los interruptores, la campana, el permiso y el inglés
- [ ] La IPA: `aps-environment` en `production`, y los avisos en el iPhone

## Fase 5 — Cierre

- [ ] Versión 2.1.0 (código 9)
- [ ] `AGENTS.md`, `FIREBASE.md`, `ROADMAP.md`, `DATA-MODEL.md` y `CHANGELOG.md`
- [ ] PR
- [ ] Producción, cuando Alberto lo pida: reglas, índices y funciones con `-P prod`
