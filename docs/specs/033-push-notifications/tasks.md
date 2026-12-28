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

- [x] `domain/notifications`: `NotificationSettings`, `NotificationType` y `PushTokens` (`expect`/`actual`)
- [x] `FirestoreNotificationRepository`: ajustes, silenciar, registrar y dar de baja el móvil
- [x] Casos de uso, y `RegisterDeviceUseCase` desde `SessionViewModel`: al entrar y con cada token nuevo. El servicio de Android y el delegado de iOS solo pasan el token; sin la app abierta, se registra en el siguiente arranque
- [x] `SignOutUseCase` da de baja el móvil antes de cerrar la sesión
- [x] `PendingVehicleOpen` con destino (`map` o `detail`), y `TabShell` que abre el detalle
- [x] Android: `firebase-messaging`, `AparkMessagingService`, los tres canales, el icono y el *manifest*; `MainActivity` lee `target`
- [x] iOS: `FirebaseMessaging`, el `AppDelegate`, el puente del token, `target` en el delegado, y `aps-environment` en los dos *entitlements*
- [x] *Push Notifications* en el App ID de debug: lo añadió Xcode al firmar para el iPhone

## Fase 3 — La interfaz

- [x] *Cuenta*: la sección «Notificaciones», con los cuatro interruptores y el aviso de permiso desactivado
- [x] El detalle: la campana en la barra, con *snackbar* y «Deshacer»
- [x] `TabShell`: el diálogo del permiso, una vez por instalación, en cuanto hay algún vehículo (`PendingCountViewModel.hasVehicles`); y los canales de Android con su nombre
- [x] Los textos en es, en y fr

## Fase 4 — Verificación

- [x] Tests de Kotlin: `NotificationsTest` (ajustes por defecto, idioma, destino al tocar, cuándo reescribir el móvil). 222 en verde
- [x] `testDebugUnitTest`, `compileTestKotlinIosSimulatorArm64`, `compileDebugKotlinAndroid` y `xcodebuild` del simulador
- [x] En `apark-dev`, por el MCP: los `devices` al entrar, y los envíos en los logs (`Notified`, `sent: 1`)
- [x] Alberto, con dos cuentas, Android e iPhone en debug: aparcar en los dos sentidos, abrir y resolver incidencias, tocarlos, los interruptores y la campana
- [x] El canal «Aparcamientos» de Android pasa a importancia alta, con id nuevo (`parking`): con la de por defecto el aviso entraba en la bandeja sin banner y no se veía
- [x] Los vencimientos en un móvil de verdad, forzando el job de Cloud Scheduler, y el inglés
- [x] La IPA: `aps-environment` en `production`, en la firma y en el perfil
- [x] Los avisos en la release, en iPhone y en Android: Alberto, con la 2.1.0 en producción (2026-12-26)

## Fase 5 — Cierre

- [x] Versión 2.1.0 (código 9)
- [x] `AGENTS.md`, `FIREBASE.md`, `ROADMAP.md`, `DATA-MODEL.md` y `CHANGELOG.md`
- [x] PR: [#69](https://github.com/albertomv10/AparK-KMP/pull/69)
- [x] Producción: reglas, índices y funciones, desplegado por Alberto el 2026-12-26
