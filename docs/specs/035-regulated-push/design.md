# Design: El fin del aparcamiento regulado, a todos los miembros

- **Spec**: [spec.md](spec.md)
- **Estado**: Aprobado (2026-12-26)
- **Tareas**: [tasks.md](tasks.md)

## Contexto

Hoy la hora de fin de la zona regulada solo avisa en el móvil de quien la puso (spec 030). Probando la
2.1.0 en producción, Alberto pide que se enteren también los demás, por si a esa persona se le pasa.

Decidido con él:
- el aviso a los demás sale **5 minutos antes**;
- quien puso la hora **no** recibe el push: ya tiene el de su móvil.

La spec está en `docs/specs/035-regulated-push/spec.md`. Se apoya en el envío de la spec 033
(`functions/src/notifications.ts`, `deliver`), que ya filtra por ajustes y silenciados, no repite y
limpia tokens.

## Enfoque

```
guardar la hora → cambia lastLocation.regulatedUntil
  → scheduleRegulatedNotice (trigger) encola una tarea para «fin − 5 min»
    → notifyRegulatedEnd (tarea) relee el vehículo; si la hora sigue siendo esa, avisa
```

- **Cloud Tasks**, con una función `onTaskDispatched`: ejecuta a una hora exacta. Admite hasta 30 días
  y las reglas de la app permiten como mucho 8.
- **Nunca se cancela una tarea.** Al ejecutarse compara su hora con la del vehículo: si se volvió a
  aparcar, se cambió, se quitó o se borró el vehículo, no hace nada.
- Descartado: una función cada minuto. Se ejecutaría unas 43.000 veces al mes para casi nunca avisar.

## Datos y reglas

- **`vehicles.lastLocation.regulatedBy`**: el uid de quien puso la hora. Hoy solo se guarda quién
  aparcó, y pueden ser personas distintas.
  - Se escribe y se borra junto con `regulatedUntil`.
  - Aparcar otra vez lo borra solo, porque reescribe la ubicación.
- **`users.notifications.regulated`**: el quinto interruptor. Si falta, está encendido.
- **`firestore.rules`**:
  - la rama de la spec 030 admite cambiar `regulatedUntil` y `regulatedBy`, y nada más;
  - si `regulatedBy` cambia, tiene que ser quien escribe, `null` o ausente;
  - `notificationSettingsOk` admite `regulated`, booleano.
- Sin índices nuevos ni migración.

**La 2.1.0 sigue funcionando:** ignora los campos nuevos, y cambiar solo la hora sigue permitido.

## Servidor (`functions/src/`)

**`notificationPlan.ts`** (puro, sin imports):
- `NoticeType` gana `regulated`, con destino `map`;
- `REGULATED_LEAD_MS`, 5 minutos;
- `regulatedNoticeAt(before, after, now)`: cuándo avisar, o `null` si la hora no cambió, no hay o quedan
  5 minutos o menos;
- `regulatedMinutesLeft(vehicle, until, now)`: los minutos que quedan, redondeados hacia arriba, o `null` si la hora
  ya no es esa o ya pasó;
- `regulatedLogKey(vehicleId, until)`: poner 10:00, cambiar a 11:00 y volver a 10:00 deja dos tareas,
  pero sale un solo aviso.

**`notificationText.ts`**, `regulatedText(vehicle, parker, minutes, language)`:
- título: el vehículo;
- cuerpo: «Quedan 5 minutos de zona regulada. Lo aparcó Edu.»;
- a quien lo aparcó no se le dice quién fue, y sin nombre se omite la frase;
- dice los minutos y no la hora, porque el servidor no sabe la zona horaria de cada móvil.

**`notifications.ts`**:
- los dos *handlers*, `scheduleRegulatedNoticeHandler` y `notifyRegulatedEndHandler`;
- `Notice` gana `expiresAt` opcional, que pone `android.ttl` y `apns-expiration`: un móvil apagado que
  vuelve después de la hora no recibe un aviso que ya no es verdad;
- `Device` gana `uid`, y `text` lo recibe, para distinguir a quien aparcó;
- el canal de Android es **`parking`**, que ya existe con banner también en la 2.1.0. Un canal nuevo no
  existiría en los móviles sin actualizar;
- en el emulador **no se encola**: escribe «Would schedule» en el log. Si no, el SDK podría crear una
  tarea real en Google.

**`index.ts`**: exporta `scheduleRegulatedNotice` (`onDocumentUpdated`) y `notifyRegulatedEnd`
(`onTaskDispatched`, 3 intentos). `onTaskDispatched` se importa de `firebase-functions/v2/tasks`, no del
*barrel*.

**`notifyRegulatedEnd` va en `europe-west1`**, y el resto sigue en `europe-west4`. El primer despliegue
en `apark-dev` lo descubrió: Cloud Tasks no existe en `europe-west4`. `europe-west1` es la otra región con
una copia completa de una base `eur3`.

## App (`commonMain`)

- `Vehicle.LocationModel.regulatedBy: String? = null` y su ruta en `FirestoreConstants`.
- `SetRegulatedUntilUseCase` recibe `AuthRepository` y pasa el uid, como `SetVehicleMutedUseCase`;
  `FirestoreVehicleRepository.setRegulatedUntil` escribe o borra los dos campos. `RegulatedParkingViewModel` no cambia.
- `NotificationType.REGULATED("regulated")`, después de `PARKING`.
- *Cuenta*: la fila «Zona regulada», «5 minutos antes de la hora que puso otro miembro», con el
  icono `Timer` y textos en es, en y fr. La sección ya recorre el `enum`.
- Swift y Android no cambian: el toque ya abre el mapa.
- Versión **2.2.0 (10)**, en `libs.versions.toml` y en `Config.xcconfig`.

## Riesgos

- **Permisos del primer despliegue.** Para una función de tareas, el despliegue no asigna permisos si no
  se declara `invoker`. La cuenta de servicio de las funciones necesita encolar, usar la cuenta de la
  tarea e invocar la función. Se comprueba en `apark-dev`; si falta un rol, digo cuál y Alberto decide,
  y queda en `FIREBASE.md` antes de producción.
- **Orden en producción:** primero reglas y funciones, después las apps. Al revés, la 2.2.0 no podría
  guardar la hora.
- **Mezcla con la 2.1.0:** si la hora la pone o la cambia un móvil sin actualizar, `regulatedBy` falta o
  es de la persona anterior, y el aviso puede llegar a quien no toca o faltarle a alguien. Se acepta
  hasta que actualicen los pocos móviles que hay.

## Fases

1. Rama `feature/regulated-push` desde `origin/main`; `design.md` y `tasks.md`.
2. Servidor y reglas, con sus tests.
3. App, con sus tests.
4. Despliegue de reglas y funciones en `apark-dev`, y prueba de una tarea real.
5. Alberto lo prueba en los móviles; después documentación, commit y PR. Producción, cuando él lo pida.

El borrador de la spec 034 se queda sin commitear.

## Verificación

**Yo:**
- `tools/test/notifications.test.ts`: cuándo se programa, cuándo se descarta, los minutos, los textos en
  tres idiomas y los destinatarios;
- `regulated.rules.test.ts` y `users.rules.test.ts`: poner la hora con el uid propio, con el de otro, sin
  él (2.1.0), quitarla, y el interruptor nuevo;
- en Kotlin, `NotificationsTest` y un test del caso de uso;
- en paralelo donde no se pisen: el build de funciones y los tests de `tools`; con Gradle,
  `testDebugUnitTest`, `assembleDebug` y las dos compilaciones de iOS en una sola invocación;
- `xcodebuild` del simulador, y la sección de *Cuenta* en el emulador Android `emulator-5554`;
- en `apark-dev`, con un vehículo de prueba: la tarea sale a su hora, y no avisa si la hora cambia. Se
  mira en los logs.

**Alberto, con dos móviles en debug:**
- poner la hora a unos 8 minutos: a los 3 llega al otro móvil, y no al que la puso;
- cambiarla, quitarla o volver a aparcar: no llega;
- el interruptor, la campana y tocar el aviso;
- que el aviso local sigue funcionando.
