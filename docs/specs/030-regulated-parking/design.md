# Design: El aparcamiento regulado

- **Spec**: [spec.md](spec.md)

## Context

La [spec 030](spec.md) está aprobada, en la rama `feature/regulated-parking`. El caso: aparcar en zona
regulada y que el móvil avise antes de que acabe el tiempo, o antes de que empiece el horario de pago.

Ya decidido con Alberto:
- la hora se pone **después** de aparcar, desde la tarjeta o el detalle; aparcar sigue siendo un toque;
- se pone una **hora de fin**, con atajos de +30 min, +1 h y +2 h;
- el aviso llega **antes**: 5, 10, 15 o 30 minutos, y 10 por defecto;
- **«Como alarma»** solo donde se pueda hacer bien.

Lo que dijo la exploración:
- **Volver a aparcar reescribe `lastLocation` entero** (`FirestoreVehicleRepository.updateVehicleLocation`,
  `.update("lastLocation" to location)`).
- **La rama de aparcar de las reglas exige que quien escribe firme `lastLocation.user.email`**, así que
  un miembro no puede tocar el aparcamiento de otro con ella.
- **La app no tiene nada de notificaciones**: ni código, ni permisos, ni receptores, ni `AppDelegate`.
  Tampoco hay forma de abrirla en un vehículo desde fuera. Lo más parecido es «Ver en el mapa»
  (`TabShell.showOnMap`, `mapFocusVehicleId`).
- **iOS sale desde la 18.2.** AlarmKit existe desde iOS 26, y en el SDK instalado (26.1) tiene:
  - `AlarmManager.AlarmConfiguration.alarm(schedule: .fixed(Date), attributes:)`;
  - `cancel(id:)`;
  - `requestAuthorization()`.
  Es Swift con genéricos, así que hace falta un puente en Swift. No pide entitlement, solo
  `NSAlarmKitUsageDescription`. Debería funcionar sin la cuenta de pago; se confirma al probarlo.
- **Android 14 niega por defecto `SCHEDULE_EXACT_ALARM`**, y `setAlarmClock` también la necesita.
  `USE_EXACT_ALARM` está reservada por Play a apps de reloj y calendario. Sin el permiso, un aviso
  inexacto puede llegar **hasta una hora tarde**, y más en Doze.

## Las preguntas abiertas de la spec

1. **Dónde se guarda la hora: `lastLocation.regulatedUntil`**, en milisegundos desde la época. Es un
   instante, no un día.
   - **Volver a aparcar la borra sola** (criterio 7). Hoy la escritura del aparcamiento codifica los
     valores por defecto, así que deja `null`. Una 1.4 que aparca tampoco la escribe.
   - **`null` y «ausente» significan lo mismo:** que no hay hora.
   - **Cualquier miembro puede ponerla o quitarla.** Para eso hay una **rama nueva de reglas**, como la
     de la ubicación predeterminada:
     - en el documento solo cambian `lastLocation` y `updatedAt`;
     - **dentro de `lastLocation` solo cambia `regulatedUntil`**: `lastLocation.diff(...).affectedKeys().hasOnly(['regulatedUntil'])`;
     - el vehículo tiene que estar aparcado;
     - el valor es `null`, ausente, o un entero entre 1 y `request.time.toMillis()` + 8 días.
   - **La rama de aparcar** valida también `regulatedUntil` si viene.
2. **Programar el aviso sin servidor:**
   - **Android:** `AlarmManager` y un `BroadcastReceiver` que publica la notificación.
     - Con permiso de alarmas exactas (`canScheduleExactAlarms()`, que siempre es `true` antes de
       Android 12), el aviso usa `setExactAndAllowWhileIdle`, y la alarma `setAlarmClock`.
     - Sin permiso, el aviso usa `setAndAllowWhileIdle`, y la hoja lo dice: «Puede llegar con
       retraso», con un botón que abre `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`.
     - Se declara `SCHEDULE_EXACT_ALARM`, que la persona concede en «Alarmas y recordatorios». No
       `USE_EXACT_ALARM`, que Play reserva.
   - **iOS:** `UNUserNotificationCenter` desde Kotlin, con un `UNTimeIntervalNotificationTrigger` y el
     id `parking-<vehicleId>`.
3. **La alarma:**
   - **iOS 26 o posterior:** AlarmKit, desde un puente en Swift. En iOS 18 a 25 la casilla no sale.
     Si se niega el permiso de alarmas, se avisa con una notificación normal, y la hoja lo dice.
   - **Android:** suena desde la app, como la del Reloj. *Cambiado tras probarlo en el Xiaomi:* la
     primera versión era una notificación en un canal con sonido de alarma, y HyperOS la callaba en
     silencio, sin «Detener» ni «Posponer».
     - programada con `setAlarmClock`, así que exige el permiso de alarmas exactas. Sin él, la casilla
       sale desactivada con el mismo botón;
     - al llegar la hora, el receptor arranca `ParkingAlarmService`, un servicio en primer plano de
       tipo `systemExempted`, el que Android reserva a las alarmas de apps con alarmas exactas;
     - el servicio reproduce el tono de alarma con `USAGE_ALARM` (suena en silencio), vibra, pide el
       foco de audio y se calla solo a los 10 minutos, dejando una notificación normal;
     - su notificación, en un canal sin sonido, lleva «Detener» y «Posponer 5 min», y abre
       `ParkingAlarmActivity` sobre la pantalla de bloqueo con `setFullScreenIntent`;
     - **la pantalla completa** (`USE_FULL_SCREEN_INTENT`) la concede la persona en Android 14+, porque
       Play solo la da por defecto a apps de reloj y llamadas. Sin ella queda la notificación
       emergente con sus botones, y la hoja ofrece abrir el ajuste. En Xiaomi hace falta además
       «Mostrar en pantalla de bloqueo», que la app no puede comprobar.
   - **Se descarta la app de Reloj** (`ACTION_SET_ALARM`): no deja cancelar la alarma sin pasar por su
     pantalla, y el criterio 7 pide cancelarla al volver a aparcar.
4. **Cancelar al volver a aparcar.**
   - Cada móvil guarda en DataStore lo que ha programado: `vehicleId → {until, minutesBefore, asAlarm}`.
   - Un `ParkingRemindersViewModel`, en `TabShell` como `PendingCountViewModel`, escucha los
     vehículos, con `catchListenerFailure`. Si un vehículo ya no está, o su `regulatedUntil` no es el
     programado, **cancela y olvida**.
   - Solo puede hacerlo con la app abierta. **En el peor caso, avisa de un aparcamiento que ya no
     existe**, y el texto lleva la hora para que se note. Se acepta: no hay push.
   - Al cerrar sesión la lista queda vacía, así que se cancela todo.
5. **Versiones anteriores:** una 1.4 lee el campo nuevo sin problemas, porque gitlive ignora lo que no
   conoce, como pasó con `atDefaultPlace` en la spec 024. Al aparcar, lo borra, que es justo el
   criterio 7.

## Dominio y datos

- **`Vehicle.LocationModel`** gana `regulatedUntil: Long? = null`.
- **`domain/model/RegulatedParking.kt`**, todo puro y con tests:
  - `endAt(time: LocalTime, now: Instant, tz): Instant`: hoy, o mañana si esa hora ya pasó;
  - `endIn(duration, now)`, para los atajos;
  - `reminderOptions(until, now)`: los minutos (5, 10, 15, 30) cuyo aviso aún no ha pasado;
  - `regulatedStatus(until, now, tz)`: `Until(time, tomorrow)` o `Ended(time, yesterday)`. Devuelve
    `null` si terminó hace más de 12 horas, para no arrastrar avisos viejos.
- **El repositorio:** `VehicleRepository.setRegulatedUntil(vehicleId, until: Long?)`:
  - hace `update("lastLocation.regulatedUntil" to (until ?: FieldValue.delete), "updatedAt" to …)`,
    como `setDefaultPlace`;
  - se lanza **sin esperar**, como aparcar en la ubicación predeterminada, porque es para usarlo
    también sin cobertura.
- **El caso de uso:** `SetRegulatedUntilUseCase`.
- **Lo que guarda el móvil:** `ParkingReminderStore`, en `data/settings`, sobre el mismo DataStore:
  - `parking_reminders`: un JSON con lo programado;
  - `parking_reminder_minutes` y `parking_reminder_alarm`: lo último que se eligió, como valor por
    defecto.

## Los avisos por plataforma

**En `commonMain`, la interfaz `ParkingReminders`:**
- `schedule(ParkingReminder)`, con `vehicleId`, `title`, `text`, `triggerAt`, `asAlarm`;
- `cancel(vehicleId)`;
- `alarmAvailability`;
- `exactAvailable`.

Se registra en `AndroidModule` e `IosModule`. Los textos se calculan en común, con `getString` de los
recursos, y viajan hechos: por ejemplo, «Coche compartido: la zona regulada termina a las 9:00».

**`androidMain`:**
- **`AndroidParkingReminders`**, sobre `AlarmManager`. El `PendingIntent` va al receptor, con el id
  del vehículo como clave.
- **`ParkingReminderReceiver`:**
  - publica con `NotificationCompat` en el canal `regulated_parking` (importancia alta) o
    `regulated_parking_alarm`;
  - al tocar, abre `MainActivity` con el extra `vehicleId`;
  - después, olvida el aviso en el almacén.
- **`BootReceiver`** (`RECEIVE_BOOT_COMPLETED`): vuelve a programar lo que siga en el futuro. Koin ya
  arranca en `AparkApp`.
- **El manifiesto** gana:
  - los permisos `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM` y `RECEIVE_BOOT_COMPLETED`;
  - los dos receptores.
- **`MainActivity`** lee el extra en `onCreate` y en `onNewIntent`.

**`iosMain`:**
- **`IosParkingReminders`:**
  - la notificación con `UNUserNotificationCenter`;
  - la alarma a través de `IosAlarmBridge`, una interfaz Kotlin que Swift implementa y registra al
    arrancar, como el resto de puentes;
  - el UUID de cada alarma se guarda en el almacén.

**En Swift (`iosApp`):**
- **`AlarmBridge.swift`:** AlarmKit, con `#available(iOS 26, *)`:
  - un `AlarmMetadata` vacío;
  - `AlarmAttributes` con el título y el color de la marca;
  - `schedule`, `cancel` y la autorización.
- **Un delegado de `UNUserNotificationCenter`**, en `iOSApp.init`:
  - `willPresent` muestra el aviso aunque la app esté abierta;
  - `didReceive` pasa el `vehicleId` a Kotlin.
- **`NSAlarmKitUsageDescription`**, como `INFOPLIST_KEY_` en el proyecto, igual que la de ubicación.

**Abrir en el vehículo:** `PendingVehicleOpen`, un `StateFlow<String?>` en `commonMain`. Lo alimentan
Android y Swift. `TabShell` lo recoge, llama a `showOnMap(id)` y lo limpia. Hasta que hay sesión y
pestañas, espera.

**El permiso de notificaciones:** `NotificationPermissionHandler`, con `expect`/`actual` como
`LocationPermissionHandler`. Se pide al guardar la primera hora (criterio 9):
- Android 13 o posterior: `POST_NOTIFICATIONS`;
- iOS: `requestAuthorization`.

Si se niega, la hora se guarda igual, y la hoja dice que no podrá avisar, con
`OpenAppSettingsHandler`.

## Interfaz (`presentation/regulated`)

**`RegulatedParkingSheet`**, una `ModalBottomSheet` con su `RegulatedParkingViewModel`:
- **el título**, «Aparcamiento regulado», y el nombre del vehículo;
- **los atajos**: +30 min, +1 h y +2 h;
- **«Termina»**: «hoy a las 9:00» o «mañana a las 9:00». Al tocarlo se abre el `TimePicker` de
  Material 3 en un diálogo;
- **«Avisar»**: chips de 5, 10, 15 y 30 min antes. Los que ya no dan tiempo salen desactivados;
- **«Como alarma»**: solo donde esté disponible;
- **las notas de permisos**, cuando toque;
- **«Guardar»**, y **«Quitar»** si ya había hora.

Al guardar:
1. escribe en Firestore, sin esperar;
2. programa el aviso;
3. lo apunta en el almacén.

Al quitar, cancela y olvida.

**La tarjeta del mapa (`HomeScreen.VehicleCard`):**
- Va **al final de la fila del nombre**, que ya mide 48 dp por el icono, así que **la tarjeta no
  crece** y `CardMinHeight` no cambia.
- Solo con el vehículo aparcado:
  - **sin hora**, un `IconButton` con el icono de temporizador, que se anuncia como «Poner hora de
    fin»;
  - **con hora**, una píldora pulsable: «⏱ 9:00», «⏱ mañana 9:00», o «Terminó 9:00» en el color de
    error.

**El detalle, en «Dónde está»:**
- Una fila «Aparcamiento regulado», al estilo de `DefaultPlaceRow`.
- Dice «Hasta las 9:00», «Hasta mañana a las 9:00», «Terminó a las 9:00» o «Sin hora de fin».
- Abre la misma hoja.
- Solo sale si el vehículo está aparcado.

**El tiempo:** las horas se refrescan con un `nowFlow` cada minuto, junto a `todayFlow` en
`utils/Today.kt`.

**Textos nuevos, en es · en · fr:**
- la hoja y la fila;
- los estados;
- la notificación;
- las notas de permisos;
- el canal de Android.

## Tests

- **`commonTest`:**
  - `endAt`, con la hora pasada y futura, y en medianoche;
  - `endIn`;
  - `reminderOptions`;
  - `regulatedStatus`: hoy, mañana, terminado, terminado ayer, y más de 12 horas;
  - la serialización del almacén;
  - lo que cancela la reconciliación.
- **`tools/test/regulated.rules.test.ts`:**
  - **SÍ:** un miembro pone y quita la hora del aparcamiento de otro;
  - **NO:**
    - quien no es miembro;
    - cambiar a la vez otro campo de `lastLocation` o del vehículo;
    - un valor negativo, decimal o a más de 8 días;
    - un vehículo sin aparcar.
  - **Aparcar** sigue funcionando y deja `regulatedUntil` en `null`.

## Siembra

El «Coche compartido» aparcado con hora de fin mañana a las 9:00, para ver la píldora y la fila.

## Documentación

- **La spec 030:** `design.md` (este plan) y `tasks.md`.
- **`DATA-MODEL.md`:** `lastLocation.regulatedUntil`.
- **`AGENTS.md`:**
  - el campo en la tabla de colecciones;
  - el paquete `presentation.regulated`;
  - los avisos **locales**: qué programa cada móvil, la reconciliación, las alarmas exactas de
    Android y AlarmKit;
  - el aviso de **Xiaomi**: puede impedir que la app arranque al encender el móvil, y entonces los
    avisos no sobreviven a un reinicio. Igual que con los logs.
- **`CHANGELOG.md`.**

## Commits (en `feature/regulated-parking`)

1. `docs:` la spec, `design.md` y `tasks.md`.
2. `feat:` las reglas, sus tests y el despliegue a `apark-dev`. Lo verifico yo.
3. `feat:` el dominio, los datos, el almacén y sus tests. Lo verifico yo.
4. `feat:` los avisos por plataforma, la interfaz y la siembra. **Se commitea después de que Alberto
   lo pruebe.**
5. `docs:` el cierre, y después el PR. Antes de distribuir, las reglas se despliegan a producción con
   `-P prod`.

## Verificación

**Lo que compruebo yo:**
- `test:rules` y `typecheck`;
- `testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`;
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y `xcodebuild` en Debug.

**Con los emuladores de Firebase**, poniendo el host solo mientras pruebo:
1. **En el emulador de Android:**
   - poner la hora en la tarjeta, por ejemplo a las ahora + 6 min con aviso 5 min antes; llega la
     notificación con la app cerrada, y al tocarla abre el mapa en ese vehículo;
   - pedir y conceder los permisos;
   - **sin** el permiso de alarmas exactas, sale la nota y el aviso igualmente llega;
   - «Como alarma» con el móvil en silencio: suena y repite;
   - volver a aparcar quita la píldora y cancela el aviso: compruebo con
     `adb shell dumpsys alarm` que ya no está;
   - reiniciar el emulador mantiene el aviso.
2. **En el simulador de iOS:**
   - la notificación con la app cerrada y en primer plano, y que al tocarla abra el vehículo;
   - la casilla de alarma solo en iOS 26, que es el simulador. Si AlarmKit no suena en el simulador,
     se deja para el iPhone.
3. **Otro miembro (Edu) pone la hora:** la ven los dos, y las reglas lo dejan, comprobado por REST.
4. **Inglés, francés y tema oscuro.**

**Para Alberto, en su iPhone y en su Xiaomi** contra `apark-dev`: el aviso real a su hora, la alarma
con el móvil en silencio, y qué hace Xiaomi con los avisos y al reiniciar.
