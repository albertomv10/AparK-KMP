# Design: Notificaciones

- **Spec**: [spec.md](spec.md) — aprobada
- **Tareas**: [tasks.md](tasks.md)

## Contexto

AparK solo cuenta lo que pasa a quien abre la app. La spec 033 añade notificaciones push que manda el
servidor a los **demás** miembros de un vehículo. Hay seis avisos:
- aparcar;
- incidencia abierta;
- incidencia resuelta;
- un vencimiento a una semana;
- un vencimiento a un día;
- un vencimiento vencido.

Cada persona los controla así:
- **cuatro interruptores en *Cuenta*:** aparcar, incidencia abierta, incidencia resuelta y vencimientos;
- **silenciar un vehículo para sí**, desde el detalle.

La spec 032 dejó la clave de APNs en los dos proyectos. Con esta spec la app sube a la **2.1.0**.

Decidido con Alberto:
- un solo interruptor para los vencimientos;
- los vencimientos avisan a las 9, hora peninsular;
- «vencido» se avisa el día siguiente a la fecha;
- silenciar es una **campana en la barra del detalle**, visible para todos los miembros;
- el permiso se pide con un **diálogo la primera vez que hay al menos un vehículo**.

Lo que ya existe y se reutiliza:
- **`NotificationPermission`** (`presentation/components/NotificationPermission.kt`, con `expect`/`actual`), de la spec 030: dice si el permiso está concedido y lo pide.
- **`PendingVehicleOpen`** (`utils/PendingVehicleOpen.kt`): abrir un vehículo desde un aviso. Lo alimentan `MainActivity.openVehicleFrom` (el extra `vehicleId`) y el delegado de Swift `ParkingNotificationDelegate.didReceive` (`userInfo["vehicleId"]`). Lo consume `TabShell` con `showOnMap`.
- **`OpenAppSettingsHandler`**, para mandar a los ajustes del sistema.
- **La DataStore**: `data/settings/DataStoreSettingsRepository.kt`.
- **El índice `COLLECTION_GROUP` sobre `reminders.dueDate`**, que ya está en `firestore.indexes.json` desde la spec 025.
- **El patrón de *tools/***: funciones puras sin imports, en ficheros `*Plan.ts`, probadas desde `tools/test/`.
- **La política TTL sobre `expiresAt`** que ya usan `invites` e `incidents`.

## Datos

**`users/{uid}`**, escrito solo con `update()`, como el resto del documento:
- `notifications: { parking, incidentOpened, incidentResolved, dueDates }`, todo booleanos. Si falta un campo, vale `true`.
- `mutedVehicles: [vehicleId]`, los vehículos que esta persona ha silenciado. Un id que ya no es suyo no molesta.

Ninguno de los dos va en el vehículo: el silencio es de cada persona. Las versiones antiguas no los
leen: gitlive ignora los campos que su modelo no tiene. El `User` de Kotlin no cambia, y se leen con
un modelo aparte, `NotificationSettings`.

**`users/{uid}/devices/{installId}`**, uno por instalación:
- `token`: el token de FCM;
- `platform`: `android` o `ios`;
- `language`: `es`, `en` o `fr`, el idioma del móvil, con `es` por defecto;
- `updatedAt`;
- `expiresAt`: `updatedAt` + 60 días.

`installId` es un UUID que se guarda en la DataStore, así que reinstalar la app da otro.

**`notificationLog/{key}`**, que solo escribe el servidor y los clientes no pueden ni leer:
- sirve para no mandar dos veces el mismo aviso;
- se crea con `create()`, que falla si el documento ya existe;
- `key` es el `event.id` del trigger, o `due_{vehicleId}_{reminderId}_{tipo}_{dueDate}`;
- lleva `expiresAt` a 30 días, con TTL.

**Reglas** (`firestore.rules`):
- en `users/{uid}`, validar `notifications` (un mapa con esas cuatro claves, todas booleanas) y `mutedVehicles` (una lista de hasta 100 elementos), solo si cambian. Es el mismo patrón que la regla del nombre;
- `match /users/{uid}/devices/{id}`: su dueño puede leer, crear, cambiar y borrar. Se validan las claves, `platform` entre los dos valores, `language` entre los tres y el `token` como texto de hasta 4096 caracteres;
- `notificationLog`: todo denegado a los clientes.

**Índices**: un TTL para `devices.expiresAt` (*collection group*), otro para `notificationLog.expiresAt`, y un índice `COLLECTION_GROUP` sobre `devices.token`.

## Servidor (`functions/`)

**Las piezas puras**, sin imports y probadas en `tools/test/notifications.test.ts`:
- **`notificationPlan.ts`:**
  - `parkingNotice(before, after)`: avisa solo si `after.timestamp > before.timestamp`. Así «Deshacer», que devuelve la ubicación anterior con su hora, no avisa. Tampoco avisa si cambia solo `regulatedUntil`, o si es la misma persona a menos de 5 minutos: recolocar el pin.
  - `recipients(memberIds, actorUid, userDocs, type, vehicleId)`: los miembros menos quien lo hizo, menos quien tiene ese tipo apagado y menos quien ha silenciado el vehículo.
  - `dueNoticesFor(today, dueDate)`: `week`, `day` o `expired`, si `dueDate` es hoy + 7, hoy + 1 o ayer.
  - `datesToQuery(today)`.
- **`notificationText.ts`:** los textos en es, en y fr de cada aviso, con los nombres de los 16 tipos de incidencia y de los 4 tipos de vencimiento. Un test de `tools/` compara esos nombres con los de `composeResources/values*/strings.xml`, para que no se desincronicen.
  - Nunca incluyen la ubicación ni la nota.
  - El nombre de quien aparcó sale de `lastLocation.user.name`, o «Alguien» si no hay.
  - La plaza habitual sale de su nombre, o «su plaza».

**`notifications.ts`, los *handlers*:**
- **`notifyParking`:** `onDocumentUpdated` sobre `vehicles/{id}`. Usa `parkingNotice` y avisa del tipo `parking`.
- **`notifyIncident`:**
  - `onDocumentCreated` sobre `vehicles/{v}/incidents/{i}`: `incidentOpened`, cuyo autor es `reportedBy`;
  - `onDocumentUpdated` cuando `status` pasa de `open` a `resolved`: `incidentResolved`, cuyo autor es `resolvedBy`;
  - volver de resuelta a abierta no avisa.
- **`notifyDueDates`:**
  - `onSchedule({ schedule: "0 9 * * *", timeZone: "Europe/Madrid" })`;
  - calcula «hoy» en Madrid y consulta `collectionGroup("reminders").where("dueDate", "in", datesToQuery(today))`;
  - lee el vehículo de cada uno, desde `ref.parent.parent`, y avisa del tipo `dueDates` a **todos** los miembros, porque no hay autor.
  - Un vencimiento hecho, o con la fecha cambiada, ya no coincide. Así se cumplen los criterios 7 y 8 sin guardar nada programado.
- **`send(...)`**, común a los tres:
  1. lee con `getAll` los documentos `users` de los miembros, decide los destinatarios y lee sus `devices`;
  2. si hay a quién mandar, lo apunta en `notificationLog`; si ya estaba, no manda nada;
  3. escribe cada mensaje en el idioma de su móvil y los manda con `sendEach`;
  4. borra los dispositivos que FCM rechaza: `registration-token-not-registered` o `invalid-registration-token`. No `invalid-argument`: es también la respuesta a un mensaje mal formado, y borraría los móviles de todos.
- **El mensaje:**
  - `notification` con el título y el cuerpo;
  - `data` con `vehicleId` y `target`, que vale `map` (aparcar) o `detail` (el resto);
  - en Android, el `channelId` del grupo y un `tag`;
  - en iOS, `apns-collapse-id` (`park-{vehicleId}`): un aparcamiento nuevo sustituye al anterior del mismo vehículo en lugar de acumularse.
- **En el emulador** (`FUNCTIONS_EMULATOR`), no envía: escribe en el log a quién y qué mandaría. Así se cumple el criterio 24.
- **`claimDeviceToken`:**
  - `onDocumentWritten` sobre `users/{uid}/devices/{id}`;
  - borra cualquier otro documento de `devices` con el mismo `token`, de otra cuenta;
  - así, un móvil en el que cambia la cuenta, o cuya sesión se revocó sin cerrarla, deja de recibir los avisos de la cuenta anterior.
- **`deleteAccount`** (`account.ts`): también borra la subcolección `devices`, con `recursiveDelete`, antes que el documento.
- **`index.ts`:** exporta los cuatro, en `europe-west4`. No hay *callables* nuevas, así que App Check no cambia.

## App (Kotlin)

**`domain/notifications/`:**
- `NotificationSettings(parking, incidentOpened, incidentResolved, dueDates, mutedVehicles)`;
- `NotificationType`;
- `PushTokens`, con `expect`/`actual`: `suspend fun token(): String?` y `val language`.

**`data/repository/FirestoreNotificationRepository.kt`:**
- `observeSettings(uid)`;
- `setEnabled(uid, type, on)`: `update("notifications.parking" to on)`;
- `setMuted(uid, vehicleId, muted)`: `arrayUnion` o `arrayRemove`;
- `registerDevice(uid)`, que escribe solo si han cambiado el token o el idioma, o si han pasado 7 días desde `updatedAt`, para mantener vivo el TTL. Sin esperar al servidor, como el resto de escrituras;
- `unregisterDevice(uid)`.

**Casos de uso, cada uno con `invoke`:**
- `ObserveNotificationSettingsUseCase`, `SetNotificationEnabledUseCase`, `SetVehicleMutedUseCase`;
- `RegisterDeviceUseCase`, que se llama desde `SessionViewModel` al haber sesión y cuando el token cambia.

**`SignOutUseCase`:** primero `unregisterDevice` y después `signOut`. Si falla lo primero, se cierra la sesión igualmente: `claimDeviceToken` y el TTL lo arreglan.

**Abrir desde una notificación:**
- `PendingVehicleOpen` lleva `(vehicleId, target)`;
- `TabShell`: con `map`, `showOnMap` como hoy; con `detail`, cambia a la pestaña *Vehículos* y hace `push(VehicleDetail(id))`;
- el detalle ya dice «ya no tienes acceso» si no eres miembro;
- sin sesión, `PendingVehicleOpen` espera, como hoy.

**Interfaz:**
- **Cuenta → sección «Notificaciones»:**
  - cuatro `AparkSwitch` en un `RowGroup`;
  - si `NotificationPermission.granted` es `false`, una fila explica que están desactivadas en el sistema y ofrece «Activar», que pide el permiso o, si ya se negó, abre los ajustes. Los interruptores se ven, pero no se pueden tocar.
  - Lo lleva un `NotificationSettingsViewModel` propio, para no engordar `AccountViewModel`.
- **El detalle:**
  - un `RoundIconButton` con `Icons.Outlined.Notifications` o `NotificationsOff`, en la barra, **para todos los miembros**;
  - su descripción cambia: «Silenciar notificaciones» o «Activar notificaciones»;
  - al tocarlo, un *snackbar* confirma, con «Deshacer».
- **El diálogo del permiso:** un `AparkDialog` en `TabShell`, una vez por instalación (`notifications_asked` en la DataStore), cuando la lista de vehículos tiene al menos uno y el permiso no está concedido. Ofrece «Activar» o «Ahora no».
- **Los textos** van en `values`, `values-en` y `values-fr`, sin escapar los apóstrofos.

**Android:**
- las dependencias `firebase-messaging`, por el BOM, como App Check;
- **`AparkMessagingService`** (un `FirebaseMessagingService`):
  - `onNewToken` registra el dispositivo si hay sesión;
  - `onMessageReceived`, con la app en primer plano, construye la notificación con el mismo canal, el icono y un `PendingIntent` a `MainActivity` con los extras `vehicleId` y `target`;
  - con la app en segundo plano, la pinta el sistema, y los `data` llegan como extras al tocarla: `MainActivity.openVehicleFrom` lee también `target`;
- **tres canales**: «Aparcamientos», «Incidencias» y «Vencimientos». Se crean al arrancar, junto a los de la spec 030;
- en el *manifest*, `default_notification_channel_id` y `default_notification_icon`, un icono monocromo nuevo, `ic_stat_apark`.

**iOS:**
- **el producto `FirebaseMessaging`** del paquete `firebase-ios-sdk` que ya está;
- un **`AppDelegate`** con `@UIApplicationDelegateAdaptor`, que hace `registerForRemoteNotifications()` y pasa el token de APNs a `Messaging.messaging().apnsToken`;
- el `MessagingDelegate` pasa el token de FCM a Kotlin con un puente, `iosPushTokenProvider` y `iosOnPushTokenChanged`, en `PushTokens.ios.kt`;
- **`ParkingNotificationDelegate.didReceive`**, el de siempre, lee también `target`. `willPresent` ya enseña el *banner* con la app abierta;
- **los *entitlements***: `aps-environment` `development` en `iosApp.entitlements` y `production` en `iosAppRelease.entitlements`;
- **Alberto** activa *Push Notifications* en los dos App ID: el de debug y el de release.

**Versión:** `app-version-name = "2.1.0"` y `app-version-code = "9"` en `libs.versions.toml`.
`Config.xcconfig` no la toma de ahí: se cambia a mano a la vez (`MARKETING_VERSION` y
`CURRENT_PROJECT_VERSION`).

## Ficheros principales

- **Funciones:** `functions/src/{notificationPlan,notificationText,notifications}.ts`, `index.ts` y `account.ts`.
- **Reglas e índices:** `firestore.rules` y `firestore.indexes.json`.
- **Tests de `tools/`:** `tools/test/notifications.test.ts`, `users.rules.test.ts`, que se amplía, y `devices.rules.test.ts`, nuevo.
- **Kotlin, en `commonMain`:**
  - `domain/notifications/*`;
  - `data/repository/FirestoreNotificationRepository.kt`;
  - los casos de uso;
  - `presentation/notifications/*`: la sección de *Cuenta*, el diálogo y el `ViewModel`;
  - `TabShell.kt`, `VehicleDetailScreen.kt` y `VehicleDetailViewModel.kt`;
  - `utils/PendingVehicleOpen.kt`, `SignOutUseCase.kt` y `di/SharedModule.kt`.
- **Plataformas:**
  - `androidMain`: `AparkMessagingService.kt`, `PushTokens.android.kt`, `MainActivity.kt` y `AndroidManifest.xml`;
  - `iosMain`: `PushTokens.ios.kt`.
- **iOS:** `iosApp/iosApp/iOSApp.swift`, el `AppDelegate`, `ParkingAlarms.swift`, los dos `.entitlements` y `project.pbxproj`.
- **Documentación:** `AGENTS.md`, `FIREBASE.md`, `ROADMAP.md`, `CHANGELOG.md`, `docs/DATA-MODEL.md` y `design.md`/`tasks.md` de la spec.

## Fases

1. **Servidor:** las piezas puras con sus tests, los *handlers*, las reglas con sus tests y los índices. Despliegue en `apark-dev`.
2. **La base en la app:** el token, el registro y la baja del dispositivo, el `AppDelegate` y el servicio de Android, los *entitlements* y abrir desde una notificación.
3. **La interfaz:** la sección de *Cuenta*, la campana, el diálogo del permiso y los textos.
4. **La prueba con Alberto:** dos personas y dos móviles, primero en debug contra `apark-dev` y después en la IPA y la release de Android.
5. **La documentación**, la versión 2.1.0 y el PR. Producción solo cuando él lo pida.

## Verificación

**Lo que compruebo yo:**
- `npm --prefix functions run build` y `npm --prefix tools test`: las piezas puras, los textos comparados con los `strings.xml` y las reglas de `users` y `devices`, en el emulador;
- **en los emuladores, con el *seed***:
  - aparcar, «Deshacer», abrir y resolver una incidencia, y apagar un tipo o silenciar un vehículo en un usuario;
  - en el log de las funciones, a quién iría cada aviso y que quien lo hizo no lo recibe;
  - `notifyDueDates` lanzado a mano, con vencimientos sembrados a +7, +1 y −1 días;
- **la app:**
  - `testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`, con tests nuevos: el destino de `PendingVehicleOpen` y el `NotificationSettings` por defecto;
  - `assembleDebug`, `compileKotlinIosSimulatorArm64` y `xcodebuild` del simulador;
  - `codesign -d --entitlements -` sobre la IPA: `aps-environment` en `production`;
- **en `apark-dev`, con el MCP de Firebase:** que se crean los `devices` al entrar, que se borran al cerrar sesión, y los logs de los envíos reales.

**Lo que prueba Alberto**, con dos cuentas en dos móviles, Android e iPhone:
- los seis avisos, con la app abierta, en segundo plano y cerrada;
- tocar cada uno;
- los interruptores y la campana;
- el diálogo del permiso y negarlo;
- el idioma del móvil en inglés;
- que el aviso del aparcamiento regulado sigue funcionando.
