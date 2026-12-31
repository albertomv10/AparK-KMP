# Firebase — dos proyectos, y cómo levantar uno desde cero

AparK usa **dos proyectos de Firebase separados**:

| Entorno | Proyecto | Base de datos | Quién lo usa |
|---------|----------|---------------|--------------|
| Desarrollo | `apark-dev` | `(default)` en `eur3` | compilaciones **debug** (`com.albertomedina.apark.debug`) |
| Producción | `apark-617fd` | `(default)` en `eur3` | compilaciones **release** (`com.albertomedina.apark`) |

**Qué entorno usa la app no se decide en tiempo de ejecución.** Lo decide el fichero de
configuración que entra en el binario:

- **Android**: el plugin de Google Services busca `composeApp/src/<variante>/google-services.json`
  antes que el de la raíz del módulo. `src/debug/` apunta a `apark-dev`; el de
  `composeApp/google-services.json` apunta a producción.
- **iOS**: la fase de build *Setup Firebase* copia
  `iosApp/FirebaseConfig/<configuración en minúsculas>/GoogleService-Info.plist` dentro del `.app`.

> **El client ID de Google en iOS no se declara en `Info.plist`.** Estuvo incrustado, y como
> apuntaba siempre al mismo valor, **la build de release usaba el client de debug**. Pasaba
> desapercibido porque los dos vivían en el mismo proyecto y Firebase Auth aceptaba el token igual;
> con proyectos separados deja de funcionar. Ahora se configura en `iOSApp.swift` desde
> `FirebaseApp.options.clientID`, que sigue al entorno solo. Lo que **sí** sigue en `Info.plist` es
> el `CFBundleURLSchemes` por el que Google devuelve el control a la app: iOS lo lee del binario
> antes de que exista Firebase, así que están registrados **los dos** entornos y cada build usa el
> que le toca.

> Antes existía un solo proyecto con dos bases de datos (`(default)` y `apark-at`), y la app elegía
> en caliente con un `AppConfig.isDebug` que venía de `BuildConfig.DEBUG` en Android y de un
> `#if DEBUG` en Swift. Toda esa cadena se ha eliminado: existía únicamente por compartir proyecto.

## Desplegar

`.firebaserc` define los alias, y **`default` apunta a desarrollo a propósito**: tocar producción
exige nombrarla.

```sh
npx firebase-tools@latest deploy --only firestore:rules            # dev, por el alias default
npx firebase-tools@latest deploy --only firestore:rules -P prod    # producción, explícito
npx firebase-tools@latest deploy --only functions -P prod
npx firebase-tools@latest deploy --only hosting -P prod            # las páginas de web/
```

`cleanupDeletedAccount` lleva reintentos, y Firebase pide `--force` la primera vez que se despliega en cada
proyecto. Hecho en los dos; en producción, el 2026-12-30.

**Hosting** (spec 034) sirve `web/`: la política de privacidad y la página de eliminar la cuenta. En el mismo sitio
pone Firebase la página que abren los correos de verificar el email y recuperar la contraseña, `/__/auth/action`.
Nuestra `Content-Security-Policy` la rompería, pero Firebase no se la añade a `/__/auth/`, aunque la regla sea `**`:
comprobado en `apark-dev` el 2026-12-29, con los dos correos de principio a fin. El dominio y los correos de
producción, en [`GOOGLE-PLAY.md`](GOOGLE-PLAY.md).

> **La trampa que esto elimina**: con un solo proyecto, `firebase.json` listaba las dos bases y
> `--only firestore:rules` las desplegaba **a las dos a la vez**. Una regla mal escrita llegaba a
> producción en el mismo comando en el que llegaba a desarrollo.

## Levantar un proyecto desde cero

Lo que se puede automatizar y lo que no. **Las filas marcadas como consola no tienen equivalente en
`firebase-tools`**: si no quedan escritas aquí, se pierden — que es exactamente lo que pasó con la
política TTL (ver [spec 007](specs/007-invite-cleanup/spec.md)).

| # | Paso | Cómo |
|---|------|------|
| 1 | Crear el proyecto | `firebase projects:create <id>` |
| 2 | Habilitar la API de Firestore y crear la base **`(default)`** (con paréntesis) en **`eur3`** | **Consola** — la API no está habilitada en un proyecto nuevo, y `firestore:databases:create` falla con 403 hasta que lo esté. **Ojo al nombre y a la región**: ver las trampas de abajo |
| 3 | Subir a plan **Blaze** | **Consola** — Cloud Functions v2 lo exige. Requiere método de pago |
| 4 | Registrar las apps Android e iOS | `firebase apps:create ANDROID/IOS --package-name/--bundle-id <id>` |
| 5 | Añadir las huellas SHA-1 y SHA-256 | `firebase apps:android:sha:create <appId> <hash>` |
| 6 | Habilitar los proveedores de Auth: email/contraseña, Google, Apple | **Consola** — y hasta que Google esté habilitado, el `google-services.json` sale **sin `oauth_client`** y el login con Google no funciona |
| 7 | Descargar las configuraciones | `firebase apps:sdkconfig ANDROID/IOS <appId> --out <ruta>` — **crea antes el directorio**: `--out` no lo hace, y si no existe el comando falla sin dejar fichero |
| 8 | Desplegar reglas y funciones | `firebase deploy --only firestore:rules,functions` |
| 9 | Crear la **política TTL** de `invites` sobre `expiresAt` | **Consola** — `firebase-tools` no tiene comando de TTL. Sin ella, las invitaciones se acumulan para siempre |
| 10 | Crear la **política TTL** del grupo de colecciones `incidents` sobre `expiresAt` | **Consola**, igual que el paso 9. Solo llevan `expiresAt` las incidencias resueltas: se borran 30 días después de resolverlas (spec 019). Sin ella se acumulan, aunque la app ya no las enseña |
| 11 | Subir la **clave de APNs** («AparK», `.p8`) en *Configuración del proyecto → Cloud Messaging*, en la app de iOS | **Consola**. Sin ella FCM no llega a los iPhone (spec 033); ya está en los dos proyectos |
| 12 | Desplegar los **índices**, que traen las políticas TTL de `devices`, `notificationLog` y `reports` y el índice de `devices.token` | `firebase deploy --only firestore:indexes`. La primera función programada, `notifyDueDates`, crea su job de Cloud Scheduler al desplegar funciones y habilita la API sola. `notifyRegulatedEnd` crea su cola de Cloud Tasks igual, en `europe-west1` |
| 13 | Crear la **alerta de las denuncias** | **Consola**, con los pasos de [Las denuncias](#las-denuncias-spec-037). Sin ella nadie se entera de que ha llegado una |

La huella SHA del paso 5 se saca del keystore de debug:

```sh
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android
```

Y los ficheros del paso 7 se generan **en cada copia del repositorio**, porque están gitignorados y
no viajan con los commits. Para la variante debug de Android hay que crear el directorio primero:

```sh
mkdir -p composeApp/src/debug
firebase apps:sdkconfig ANDROID <appId> --project dev --out composeApp/src/debug/google-services.json
```

### Tres trampas del paso 2, aprendidas a base de pisarlas

**`default` no es `(default)`.** Si en la consola escribes `default` como nombre, obtienes una base
**con nombre** que se llama así, no la base por defecto del proyecto. Se parecen tanto que no se ve
hasta que algo falla.

**`firebase deploy` crea la base que le falta, y la crea en Estados Unidos.** Si `firebase.json` no
nombra base, el deploy apunta a `(default)`; si no existe, **no falla: la crea**, y en la región por
defecto, que es `nam5`. Eso rompe la regla de que las funciones vayan a `europe-west4`, y deja los
datos fuera de la UE. **Antes de cualquier deploy contra un proyecto nuevo, comprueba qué bases hay
y dónde**:

```sh
firebase firestore:databases:list --project <id>
```

**El free tier es de una sola base por proyecto.** La segunda factura desde el primer byte, así que
una base creada por accidente no solo estorba: cuesta.

Y un detalle operativo: al borrar una base, **su ID no se puede reutilizar durante unos cinco
minutos**. El error dice exactamente cuántos segundos faltan.

## Estado de la migración a `apark-dev`

**Hecho:**

- [x] Proyecto `apark-dev` creado
- [x] Apps Android (`com.albertomedina.apark.debug`) e iOS (`com.albertomedina.apark.debug`) registradas
- [x] SHA-1 y SHA-256 del keystore de debug registradas
- [x] `google-services.json` y `GoogleService-Info.plist` de desarrollo generados (están
      gitignorados: hay que regenerarlos en cada copia del repo con el paso 7)
- [x] `.firebaserc` con alias `dev` / `prod`, y `firebase.json` con una sola base
- [x] Eliminada la cadena `isDebug` completa (Swift → Koin → nombre de base y de función)
- [x] Compila en Android e iOS-Kotlin, y `functions` pasa `tsc`

**Pendiente, y todo de consola:**

- [x] Paso 2 — Firestore `(default)` en `eur3`, edición **Standard** (la edición es inmutable;
      Enterprise añade pipelines y joins, pero `dev.gitlive` no los expone a `commonMain`)
- [x] Paso 3 — Blaze
- [x] Paso 6 — proveedores de Auth: email, Google y Apple
- [x] Paso 9 — política TTL de `invites` sobre `expiresAt` (hubo que rehacerla: la primera se fue
      con la base que se borró). Tarda en pasar de «creando» a activa; Google admite hasta 24 h
- [ ] Paso 10 — política TTL de `incidents` sobre `expiresAt` (spec 019), en `apark-dev` y en
      `apark-617fd`
- [x] Reglas desplegadas a `apark-dev` y verificadas contra el proyecto activo
- [x] Funciones desplegadas en `europe-west4`: `cleanupVehicleReferences` (trigger),
      `createVehicleInvite` y `joinVehicleWithCode` (callables)
- [x] Verificado que cada variante embebe su proyecto, mirando lo que el plugin inyecta en
      `composeApp/build/generated/res/process<Variante>GoogleServices/values/values.xml`:
      debug → `apark-dev`, release → `apark-617fd`, con `default_web_client_id` distinto en cada una
- [ ] Probar la app debug en ejecución contra `apark-dev` (registro, crear vehículo, aparcar,
      compartir)

> **El primer despliegue de funciones de 2ª generación falla, y es normal.** Firebase habilita
> Cloud Build, Artifact Registry, Eventarc, Run y Pub/Sub en la misma ejecución, y acto seguido
> intenta dar roles IAM a unas cuentas de servicio que Google todavía está creando. Sale
> `We failed to modify the IAM policy` o `Permission denied while using the Eventarc Service
> Agent`. **Se arregla esperando un par de minutos y reintentando**, no tocando permisos. Aquí
> hicieron falta tres pasadas.
>
> Y conviene desplegar con `--force` la primera vez para que configure la **política de limpieza
> de Artifact Registry**: sin ella, la imagen de contenedor de cada despliegue se queda ahí y
> factura. Ojo con esa bandera contra producción: además borra las funciones desplegadas que no
> estén en el código.

## Migrar la pertenencia de los vehículos (spec 008)

El orden importa, y saltárselo rompe cosas distintas en cada paso. Se hace **entero contra
`apark-dev` primero**, y solo después contra producción.

| # | Paso | Comando | Por qué en este orden |
|---|------|---------|------------------------|
| 1 | **Backfill** de `memberIds` | `npm run migrate --prefix tools -- --project <id> --dry-run` y luego sin `--dry-run` | Aditivo: no toca `sharedUsers` y ningún cliente se entera |
| 2 | **Desplegar las reglas** | `firebase deploy --only firestore:rules -P <alias>` | Leer sigue funcionando incluso para una app sin actualizar, porque lee documento a documento y ya pasa `uid in memberIds` |
| 3 | **Actualizar las apps** | — | Entre el 2 y el 3 una app vieja **lee pero no puede crear ni salirse** |
| 4 | **Limpieza** de `sharedUsers` | `npm run migrate --prefix tools -- --project <id> --drop-shared-users` | **Después** del 3: mientras queden reglas viejas desplegadas, ese campo aún da acceso de lectura |

El script es **idempotente** y exige `--project` siempre, para que ningún valor por defecto del
entorno decida por su cuenta contra qué base escribe.

> **Credenciales**: contra el emulador no hace falta ninguna, que es lo que permite probarlo de
> verdad. Contra un proyecto real usa las credenciales por defecto de aplicación, o sea una **cuenta
> de servicio** — la credencial más peligrosa del proyecto, porque se salta todas las reglas. Nunca
> debe entrar en el repositorio, y conviene borrarla cuando la migración termine.

## App Check

Demuestra a Firebase que quien llama es **la app genuina** y no un script con la configuración
sacada del binario — que es pública por definición, va dentro del APK y del IPA. Las reglas impiden
leer datos ajenos; App Check impide que alguien te consuma la cuota llamando a las *callables* en
bucle.

No toca el código compartido: se inicializa por plataforma y **el resto de SDK de Firebase adjuntan
el token solos**. `dev.gitlive` no tiene módulo de App Check, y no hace falta.

| Build | Proveedor | Por qué |
|-------|-----------|---------|
| Android debug | `DebugAppCheckProviderFactory` | Play Integrity no funciona en emulador ni sin firma de Play |
| Android release | `PlayIntegrityAppCheckProviderFactory` | |
| iOS debug | `AppCheckDebugProviderFactory` | App Attest no funciona en el simulador |
| iOS release | `AppAttestProviderFactory` | |

La dependencia del proveedor de depuración de Android es `debugImplementation`, así que **no existe
siquiera** en una build de release.

### Los dos pasos, y por qué no se hacen juntos

**1. Mandar tokens** (lo que hace el código). Firebase los recibe y los cuenta, pero **no rechaza a
nadie**. Instalarlo es inofensivo.

**2. Activar la exigencia** (*enforcement*, en la consola, por servicio). Firebase **rechaza toda
petición sin token válido**.

> **La exigencia es por servicio, no por plataforma ni por app**, y activarla antes de que todos los clientes hagan el 1 deja fuera a la app entera, no una
> función suelta. El orden correcto es: desplegar la app → distribuirla → mirar en la consola las
> métricas de App Check hasta que casi todas las peticiones lleguen verificadas → y **entonces**
> activar la exigencia, servicio por servicio.

### iOS: App Attest, desde la spec 032

Hasta el 2026-12-18 iOS no podía atestiguar: App Attest exige el Apple Developer Program de pago.
Con la cuenta (spec 032):

- **Los *entitlements*, uno por configuración**: `iosApp/iosApp/iosApp.entitlements` (Debug, App
  Attest en `development`) e `iosAppRelease.entitlements` (Release, en `production`). Firebase **no
  acepta** tokens del entorno `development`, así que solo la Release cuenta como verificada; la
  Debug usa el proveedor de depuración y habla con `apark-dev`.
- ***IOS AparK RELEASE* tiene App Attest registrado** en App Check de `apark-617fd` desde el
  2026-12-20. Sin ese registro, los tokens llegan pero son «no válidos»: es fácil olvidarlo, porque
  la app funciona igual mientras la exigencia esté apagada.
- **Verifica tanto la IPA *ad hoc* de App Distribution como la release ejecutada desde Xcode.**
  Había un informe en los foros de Apple de una IPA *ad hoc* atestiguando en el *sandbox* pese al
  *entitlement*; aquí no pasa. Comprobado en las métricas (100 % tras el registro) y en los logs de
  `getVehicleMembers` (`"app":"VALID"`). DeviceCheck, la alternativa prevista, no hizo falta.

### Lo que dicen las métricas de producción (diciembre de 2026)

Comprobado el 2026-12-09 en `apark-617fd`, en la consola (*App Check → APIs → Cloud Firestore →
Supervisión*, últimos 30 días): de ~1,1 K peticiones, **235 verificadas**, 804 con un token **no
válido**, 11 de clientes desactualizados y 0 sin token. En los últimos 7 días, las 322 no válidas.

- **Android release llega verificado, aunque la app no esté en Google Play.** Las APK de App
  Distribution, firmadas con la clave de release, consiguen su token de Play Integrity: la app
  *Android AparK RELEASE* está registrada con Play Integrity, la huella SHA-256 registrada es la del
  certificado de release, y la *Google Play Integrity API* del proyecto de Cloud responde 200 sin
  errores. Si alguna vez se cambia de clave de firma, hay que registrar la huella nueva, o Android
  pasa a «no válido».
- **Los «no válidos» eran los iPhone**, hasta la spec 032. Sin App Attest el SDK mandaba un token de
  relleno que no es un JWT: en los logs de las callables se veía como `Decoding App Check token
  failed`, seguido de `Allowing request with invalid AppCheck token because enforcement is
  disabled`. Si vuelve a aparecer, lo primero es mirar que el proveedor siga registrado.
- **Los «desactualizados»** son peticiones sin token de instalaciones anteriores a App Check.
- **El gráfico no separa por app**: suma todas. Lo que dice de qué plataforma viene cada cosa es el
  registro de la pestaña *Apps*, no el gráfico. Los logs de las funciones tampoco dicen la
  plataforma.
- Las dos apps de debug no cuentan: hablan con `apark-dev`.
- **2026-12-20**: con App Attest registrado, la última hora llega verificada al 100 %.
- **2026-12-29**, últimos 7 días: ~2 K peticiones a Firestore, el **99 % verificadas**. Quedan 21 no
  válidas, todas del 22 de diciembre; desde entonces, el 100 %. Sin clientes desactualizados ni peticiones
  sin token. Las 33 llamadas a las *callables* desde el 20, también verificadas. Las dos apps que la
  consola da por «sin registrar» son las de debug, que hablan con `apark-dev`.

### La exigencia: cuándo y cómo

1. **Esperar 7 días** con los iPhone en una build que atestigua (la IPA, o la release desde Xcode),
   desde el 2026-12-20. Como pronto, el **2026-12-27**.
2. **Mirar *App Check → Cloud Firestore → Supervisión*** en `apark-617fd`: ≥ 99 % verificadas. Con
   tan pocos usuarios el porcentaje engaña, así que también cuántas «no válidas» quedan y de dónde
   vienen: deben ser instalaciones viejas conocidas.
3. **Firestore**: *Aplicar* en esa misma pantalla. Lo hace Alberto, en la consola.
4. **Un día después, las *callables***: `enforceAppCheck` en su código, desplegado con `-P prod`.
   El valor sale de `ENFORCE_APP_CHECK` en `functions/.env.apark-617fd`, que solo se carga al desplegar
   en ese proyecto, así que `apark-dev` y el emulador siguen sin exigir. El fichero va en el repositorio:
   no guarda secretos. Separado de Firestore para saber cuál de los dos rompe algo, si algo
   se rompe.
5. **Volver atrás**: el mismo botón en la consola, o `ENFORCE_APP_CHECK=false` en ese fichero y desplegar.
6. **Comprobarlo**: abrir el detalle de un vehículo en un iPhone y en un Android, y mirar en los logs de
   `getVehicleMembers` que diga `"app":"VALID"`. Los rechazos responden 401; en el log, un token no válido
   sale como `Callable request verification failed`, pero **uno que falta sale como `passed`, con
   `"app":"MISSING"`**.

Fechas en que se encendió cada una: **Firestore, el 2026-12-29** (en la primera hora, 237 peticiones y las 237
verificadas), y **apagada desde el 2026-12-30** mientras Google Play revisa la prueba cerrada
([`GOOGLE-PLAY.md`](GOOGLE-PLAY.md), apartado 6); las *callables*, *pendientes*. Al aprobarla se enciende otra vez la
de Firestore, y al día siguiente se despliegan las *callables*.

**Para leer los logs de producción, `functions:log` no sirve**: a 2026-12-20 solo enseñaba entradas
hasta el 17, como si no hubiera llamadas. La herramienta `functions_get_logs` del MCP de Firebase sí
las da, con `"verifications":{"app":"VALID","auth":"VALID"}` por llamada. Lee el proyecto activo, así
que hay que cambiarlo a `prod` y **devolverlo a `default` al terminar**: `default` es desarrollo a
propósito.

### El token de depuración

El proveedor de depuración imprime en el log un token que hay que **registrar a mano** en la consola
(*App Check → la app → Administrar tokens de depuración*). Es **uno por instalación**: cada
dispositivo y cada emulador genera el suyo.

```sh
adb logcat | grep -i DebugAppCheckProvider
```

En iOS aparece en la consola de Xcode al arrancar.

Sin registrarlo no pasa nada mientras la exigencia esté apagada — pero tus pruebas no contarán como
verificadas en las métricas, que son justo lo que dice cuándo es seguro encenderla.

## La cuenta de Apple (spec 032)

**Apple Developer Program de pago desde el 2026-12-18**, Team ID `7669724259` — el mismo que ya
llevaba `DEVELOPMENT_TEAM`. Firma automática en Xcode, en Debug y en Release.

### Las dos claves `.p8`

Apple deja descargarlas **una sola vez**, así que viven en el gestor de contraseñas de Alberto, nunca
en el repositorio. Cada una tiene su *Key ID*, que se ve en el portal (*Keys*).

| Clave | Servicios | Dónde está copiada |
|-------|-----------|--------------------|
| «AparK» | APNs, DeviceCheck, Sign in with Apple (App ID principal `com.albertomedina.apark`) | APNs de `apark-dev` y `apark-617fd`; proveedor Apple de Auth de `apark-617fd` |
| «AparK debug» | Sign in with Apple (App ID principal `com.albertomedina.apark.debug`) | Proveedor Apple de Auth de `apark-dev` |

**Por qué dos.** Una clave de Sign in with Apple va atada a un App ID principal, y el de debug tiene
que ser **principal**, no agrupado con el de release. Agrupado, Xcode no consigue firmar la debug:
«The capability associated with "APPLE_ID_AUTH" could not be determined», sin más pistas. Y Firebase
necesita la clave del bundle que inicia sesión para **revocar** el token al borrar una cuenta.

### Sign in with Apple en Firebase

- **El proveedor Apple de Auth**, en cada proyecto: *Services ID*, *Team ID*, *Key ID* y la clave
  privada. Sin los tres últimos se puede entrar, pero **revocar falla**, y sin revocar la app no
  borra la cuenta.
- **El Services ID es `com.albertomedina.apark.signin`**, con los dominios
  `apark-617fd.firebaseapp.com` y `apark-dev.firebaseapp.com` y sus `/__/auth/handler` como URL de
  vuelta.
- **Una cuenta de Google con gmail, o de contraseña con el email verificado, se vincula sola** al
  entrar con Apple con el mismo email: Apple es un proveedor de confianza para Firebase. Con «Ocultar
  mi email» el email es otro y se crea una cuenta nueva; para unirla está «Vincular con Apple» en
  *Cuenta*.

### App Distribution en iOS

TestFlight pasa por la revisión de Apple para quien no es del equipo de App Store Connect; App
Distribution no, a cambio de que **solo instalan los iPhone registrados** en el portal (hasta 100 por
año de membresía). Para tres personas que prueban cada cambio, compensa.

```sh
tools/ios/distribute.sh --dry-run   # archiva y exporta la IPA en build/ios-distribution, sin subir
tools/ios/distribute.sh             # y la sube al grupo ios-testers de apark-617fd
```

- **Subirla es enviarla a otras personas**: se lanza cuando Alberto lo decide.
- El número de build es `<versionCode>.<commits>` (p. ej. `8.175`), solo para esa build; las notas
  dicen la versión, la rama y el commit.
- La exportación es *release-testing* (*ad hoc*) con firma automática: `-allowProvisioningUpdates`
  deja que Xcode regenere el perfil con los iPhone que haya registrados.
- **No va en el CI**: necesitaría el certificado de distribución en los secretos. Se puede hacer
  cuando llegue TestFlight.

**Añadir un tester:**
1. Invitarlo al grupo `ios-testers` en App Distribution de `apark-617fd`.
2. Abre el email **en su iPhone** y registra el dispositivo.
3. App Distribution avisa con su UDID; se registra en el portal de Apple (*Devices → +*).
4. Volver a ejecutar el script: el perfil nuevo lo incluye.

### Cuando Xcode no firma

- **Un error sin motivo**, o «no account», suele ser la sesión de la cuenta caducada en Xcode:
  *Settings → Accounts*, y volver a entrar.
- **«APPLE_ID_AUTH could not be determined»**: el App ID tiene Sign in with Apple agrupado en vez de
  principal (ver arriba).
- **Tras cambiar una capacidad en el portal**, el perfil tarda unos minutos en regenerarse; *Try
  Again* en *Signing & Capabilities*.
- **«Revoke certificate… its private key is not installed in your keychain»**, y la clave sí está: con
  `security find-identity -v -p codesigning` sale el certificado. Pasó con un Xcode abierto desde antes de
  que se creara desde la terminal; se cancela y se reinicia Xcode, sin revocar.

## Notificaciones (spec 033)

FCM manda los avisos desde las funciones de `notifications.ts`; las apps solo registran su token en
`users/{uid}/devices`. En iOS, FCM entrega a través de APNs con la clave «AparK» del paso 11.

- **Comprobar un envío**: en los logs de `notifyParking`, `notifyIncidentOpened`,
  `notifyIncidentResolved` o `notifyDueDates`, la línea `Notified` dice a cuántos destinatarios y
  móviles, cuántos aceptó FCM (`sent`) y cuántos tokens borró por muertos (`removed`). Que FCM lo
  acepte no quiere decir que se vea: en Android depende del canal (ver `AGENTS.md`).
- **Lanzar los vencimientos sin esperar a las 9**: Google Cloud → Cloud Scheduler →
  `firebase-schedule-notifyDueDates-europe-west4` → *Forzar ejecución*. No repite lo que ya avisó ese
  día: `notificationLog` lo impide.
- **Los móviles de una persona**: `users/{uid}/devices`. Se crean al entrar, se borran al cerrar sesión
  y, si no, la política TTL los borra 60 días después de la última vez que la app se abrió.

### El fin del aparcamiento regulado (spec 035)

`scheduleRegulatedNotice` encola una tarea de **Cloud Tasks** para 5 minutos antes de la hora de fin, y
`notifyRegulatedEnd` la ejecuta.

- **`notifyRegulatedEnd` va en `europe-west1`**: Cloud Tasks no existe en `europe-west4`. En la región
  equivocada, el despliegue crea la función y falla en la cola (`Location 'europe-west4' is not a valid
  location`), y la función a medias bloquea los siguientes. `functions:delete` tampoco pudo con ella; se
  borró con un `DELETE` a la API de Cloud Functions.
- **El primer despliegue en `europe-west1`** termina con error si esa región no tiene política de limpieza
  de imágenes, aunque las funciones queden bien. Se arregla con
  `firebase functions:artifacts:setpolicy --location europe-west1`.
- **Permisos**: en `apark-dev` bastaron los que ya tenía la cuenta de servicio de las funciones.
- **Comprobarlo**: en los logs, `Scheduled a regulated parking notice` dice para cuándo (`at`, en UTC), y a
  esa hora `Notified`, o `Regulated parking notice no longer applies` si la hora cambió. Si no sale ninguna
  de las dos, no había a quién avisar: vehículo silenciado, interruptor apagado o ningún móvil registrado.

**A producción, el servidor antes que las apps**: `deploy --only firestore:rules -P prod`, después
`deploy --only functions -P prod`, y entonces la 2.2.0. Al revés, la 2.2.0 no puede guardar la hora de fin,
porque las reglas antiguas rechazan `regulatedBy`. La 2.1.0 sigue funcionando con las reglas nuevas.

### Cómo se llevó la spec 033 a producción

En este orden: `deploy --only firestore:rules,firestore:indexes -P prod`,
después `deploy --only functions -P prod`, y *Push Notifications* en el App ID de release antes de la
primera IPA con la 2.1.0.

## Las denuncias (spec 037)

`reportMember` guarda cada denuncia en `reports`, que ninguna app puede leer, y escribe una línea en su registro:
`Member reported`, con el motivo y el id. **Una alerta de Google Cloud** busca esa línea y manda un correo. Cómo se
atiende está en [GOOGLE-PLAY.md](GOOGLE-PLAY.md#atender-una-denuncia).

**El texto de esa línea es parte del filtro**: si cambia en `report.ts`, se cambia en las dos alertas.

### Crear la alerta

Una por proyecto, a mano, y **después de desplegar las funciones**. En la
[consola de Google Cloud](https://console.cloud.google.com/logs/query), con el proyecto elegido arriba:

1. *Explorador de registros*, y pegar esta consulta. Todavía no saldrá nada:

   ```
   resource.type="cloud_run_revision"
   jsonPayload.message="Member reported"
   ```

2. En la barra de los resultados, *Acciones* → **Crear alerta de registro**.
3. Nombre: `AparK: denuncia nueva`; en desarrollo, `AparK (desarrollo): denuncia nueva`. En la documentación:

   ```
   Motivo: ${log.extracted_label.reason}

   Mirarla: https://console.firebase.google.com/project/${project}/firestore/databases/-default-/data/~2Freports~2F${log.extracted_label.reportId}

   Puede haber más de una: mira toda la colección. Qué hacer: docs/GOOGLE-PLAY.md, «Atender una denuncia».
   ```

4. La consulta ya está puesta. Extraer dos etiquetas: `reason`, del campo `jsonPayload.reason`, y `reportId`, de
   `jsonPayload.reportId`.
5. Tiempo entre notificaciones: **5 minutos**, el mínimo. El cierre automático, como viene.
6. Canal: un email, que se crea ahí mismo la primera vez con *Gestionar canales de notificación*. **La dirección no se
   escribe en este repositorio.**
7. **Probarla con una denuncia de verdad**, entre dos cuentas de prueba: llega el correo, dice el motivo y el enlace
   abre el documento. Repetirlo con cada versión que toque las funciones: si dejara de funcionar, no avisaría.

Límites: un correo cada 5 minutos y 20 al día. Es gratis al menos hasta el 2027-09-01; después, 0,35 $ al mes.

### Anular los códigos sin usar

`revokeInvitesOnLeave` borra los códigos sin usar de un vehículo cuando alguien deja de ser miembro: lo quitan, sale o
elimina su cuenta. Tarda unos segundos, y respeta los creados después. En los logs sale
`Revoked unused invitations after a member left`, con cuántos.

### A producción, en este orden

1. `deploy --only firestore:rules,firestore:indexes -P prod`. Sin las reglas nuevas, aceptar las normas falla.
2. `deploy --only functions -P prod`. Sin ellas, denunciar falla.
3. `deploy --only hosting -P prod`, con la **fecha de ese día** en las normas y en la política, en los tres idiomas.
   La app enlaza a esas páginas.
4. La alerta de `apark-617fd`, con su prueba.
5. Las apps, 2.4.0. La 2.3.0 sigue funcionando con todo lo anterior.

**El paso 2 enciende App Check en todas las funciones que llama la app**, no solo en `reportMember`, si no se había
hecho ya ([GOOGLE-PLAY.md](GOOGLE-PLAY.md#6-la-prueba-cerrada), apartado 6). Si al móvil de quien revisa le falla,
como ya pasó con Firestore, no verá los nombres de los miembros y denunciar le dirá «No se ha enviado». Antes de
desplegarlas y de enviar la 2.4.0 hay que decidir si se deja apagado mientras tanto: `ENFORCE_APP_CHECK=false` en
`functions/.env.apark-617fd`.

## Tests de reglas

```sh
npm run test:rules --prefix tools
```

Arranca el emulador, pasa los tests y lo apaga. No toca ningún proyecto real. Prueban tanto lo que
**debe permitirse** como lo que **debe denegarse**, que es lo que de verdad demuestra algo: una regla
probada solo por el lado bueno pasaría igual siendo `allow read: if true`.

## Emuladores en local (spec 010)

Para recorrer la app entera sin tocar ningún proyecto real, y para que el asistente pueda entrar por
su cuenta —que es lo que esto resuelve de verdad—. Dos terminales:

```sh
npm --prefix functions run build        # el emulador de Functions ejecuta lo compilado
npm --prefix tools run emulators        # auth 9099 · firestore 8080 · functions 5001
npm --prefix tools run seed             # en otra terminal, una vez estén levantados
```

**Páralos al terminar, con Ctrl+C.** No por la memoria que ocupan, sino porque un segundo
`emulators:start` **no toma el relevo**: falla con «port taken» y se cierra. Si no lees el log con
atención, crees que hablas con los emuladores nuevos y en realidad sigues contra los viejos, con los
datos de antes — ya ha pasado. Los datos no son motivo para dejarlos vivos: son en memoria y
`npm run seed` los reconstruye idénticos.

```sh
lsof -i :9099                               # ¿queda alguno vivo?
pkill -f "firebase.*emulators:start"        # si se quedó huérfano
```

La siembra deja dos cuentas con la contraseña `Emulador1234` y tres vehículos, uno de ellos
**compartido entre las dos**:

| Cuenta | Qué tiene |
|---|---|
| `alberto@emulador.test` | los tres vehículos; es el dueño de todos |
| `edu@emulador.test` | solo el compartido, del que **no** es dueño |

Sembrar dos veces deja exactamente lo mismo: el script borra antes de escribir y usa marcas de
tiempo fijas. Y se niega a arrancar si no ve `FIRESTORE_EMULATOR_HOST` y `FIREBASE_AUTH_EMULATOR_HOST`,
para que no pueda escribir contra `apark-dev` por accidente.

### Que la app los use

La dirección va en los ficheros de configuración local, que ya están gitignorados. **El valor es el
host**: sin él, la app habla con `apark-dev` como siempre.

| Plataforma | Fichero | Valor |
|---|---|---|
| Android | `local.properties` → `APARK_EMULATOR_HOST` | `10.0.2.2` desde el emulador · la IP de tu Mac desde un móvil |
| iOS | `iosApp/iosApp/Secrets.xcconfig` → `APARK_EMULATOR_HOST` | `127.0.0.1` desde el simulador · la IP de tu Mac desde un iPhone |

Una build de **release no puede encenderlos**: en Android el `BuildConfig` que lo lee solo se genera
para la variante debug, y en iOS el código que lo lee está bajo `#if DEBUG`.

**En Android, ese mismo valor permite el HTTP sin cifrar**, que los emuladores necesitan.
- Android lo bloquea desde la 9, y sin permitirlo el inicio de sesión fallaba con «Cleartext HTTP
  traffic to 10.0.2.2 not permitted».
- Lo enciende el marcador `usesCleartextTraffic` del manifiesto, y solo en la variante debug con
  `APARK_EMULATOR_HOST` puesto.
- La debug de siempre, contra `apark-dev`, sigue sin HTTP, igual que la release.

### Lo que los emuladores NO dan

- **Google y Apple no funcionan**: los SDK nativos devuelven un token real que el emulador no
  valida. Se entra con email y contraseña.
- **Ni App Check, ni Play Integrity, ni App Attest.**
- **Ni cómo se ve nada en un dispositivo de verdad.**

### Si falla el llavero en el simulador

`ERROR_KEYCHAIN_ERROR` / `SecItemAdd (-34018) A required entitlement isn't present` al iniciar
sesión **no es un fallo de la app**: es una build hecha con `CODE_SIGNING_ALLOWED=NO`, que deja el
binario sin el *entitlement* del llavero, de modo que Firebase autentica bien pero no puede guardar
la sesión. Compila sin esa bandera.

## Borrar una cuenta (spec 012)

Desde la app lo hace la callable `deleteAccount`: limpia todo lo que la cuenta dejó en Firestore y borra la de
Auth lo último.

**Desde la consola también vale, desde la spec 034**: al borrar un usuario en *Authentication*,
`cleanupDeletedAccount` (`onUserDeleted`, en `europe-west4`) hace la misma limpieza, con reintentos. Así se atiende
a quien lo pide por email; los pasos, en [`GOOGLE-PLAY.md`](GOOGLE-PLAY.md). Tres cosas que saber:

- **En producción está desde el 2026-12-30.** Borrar allí un usuario antes de esa fecha dejaba sus datos.
- **De uno en uno.** El borrado en bloque del Admin SDK, `deleteUsers`, no la dispara.
- También salta después de borrar desde la app, y entonces no encuentra nada que hacer.

**Con Apple (spec 032), la app revoca antes de llamar a la callable**, como exige la App Store:
reautentica con Apple, revoca el token con `Auth.revokeToken(withAuthorizationCode:)` —que usa la
clave del proveedor Apple de ese proyecto— y solo entonces llama a `deleteAccount`. Si la revocación
falla, no se borra nada. Una cuenta con Apple vinculado se confirma con Apple en iPhone; en Android,
donde no hay Apple, se confirma con su otro método y no se revoca, y una cuenta solo de Apple pide
hacerlo desde un iPhone. Borrar desde la consola tampoco revoca: AparK seguiría en *Ajustes →
Iniciar sesión con Apple* de esa persona.

## Limpieza pendiente en el proyecto de producción

> **Ojo al leer las reglas de producción con el MCP**: `firebase_get_security_rules` devuelve las de
> `apark-at`, con `sharedUsers`. La base se borró, pero su publicación de reglas sigue ahí y la
> herramienta coge la más reciente que empiece por `cloud.firestore`. Las de `(default)` se ven en la
> consola.

Nada de esto es urgente, y todo es destructivo, así que está sin tocar:

1. **La huella SHA-1 duplicada.** La app *Android AparK DEBUG* de producción todavía lleva
   `60de2513…`, el keystore de debug de este equipo, que ahora también está en `apark-dev`. Mismo
   paquete + misma huella en dos proyectos es lo que dispara el aviso *"otro proyecto contiene un
   cliente de OAuth 2.0 que usa esta misma combinación"*. Se quita con:

   ```sh
   firebase apps:android:sha:delete 1:251452774471:android:e0689490ed7407c3147962 4ecfd20f96dcc3a0 --project apark-617fd
   ```

   Las huellas de la app de *release* son otras distintas y no están implicadas.

2. **Las apps de debug** (`com.albertomedina.apark.debug`, Android e iOS) de producción ya no
   sirven para nada. Conviene borrarlas, pero **las dos apps Android de producción comparten la
   misma clave de API**, así que merece comprobarse que borrar una no toca la de release antes de
   hacerlo a lo bruto.

3. ~~**La base `apark-at`** queda huérfana.~~ **Eliminada el 2026-11-23.** Tenía protección contra
   borrado, que se quita antes con
   `firestore:databases:update apark-at --delete-protection DISABLED -P prod`. Solo contenía datos de
   prueba: 4 usuarios, 6 vehículos y una colección `connectivity_test`.

4. ~~**Los usuarios de prueba siguen en el pool de Auth de producción.**~~ **Limpiados el
   2026-11-23**: se borraron los 11 usuarios de Auth sin documento en `users` de `(default)`, tras
   comprobar que ninguno era miembro de un vehículo.
