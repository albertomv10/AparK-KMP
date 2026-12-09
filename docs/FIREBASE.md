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
```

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

### iOS está bloqueado por la cuenta de Apple

**App Attest exige el Apple Developer Program de pago** (99 $/año). Hacen falta tres cosas que hoy
no están: la membresía, el *entitlement* `com.apple.developer.devicecheck.appattest-environment`
—el proyecto no tiene ningún fichero de entitlements— y distribución por TestFlight o App Store,
porque App Attest no funciona en builds instaladas de lado. **DeviceCheck**, la alternativa, pide
una clave `.p8` del portal de desarrollador, que también es de pago.

El Team ID para el formulario de registro sale del propio proyecto: `DEVELOPMENT_TEAM` en
`project.pbxproj`. Registrarlo ya es inofensivo y deja el terreno preparado.

> **Consecuencia para el despliegue, y es la que importa**: la exigencia **no se activa por
> plataforma, sino por servicio**. No existe un «exigir solo en Android»: al encenderla para
> Firestore, Firebase rechaza toda petición sin token válido venga de donde venga. Con iOS sin
> atestar, eso deja fuera a los iPhone.
>
> Así que **App Check queda listo pero dormido**, y se enciende como parte de preparar la
> publicación —cuando exista la cuenta de Apple—, no antes.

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
- **Los «no válidos» son los iPhone.** *IOS AparK RELEASE* no tiene proveedor registrado, y sin
  App Attest el SDK manda un token de relleno que no es un JWT. En los logs de las callables se ve
  como `Decoding App Check token failed`, seguido de `Allowing request with invalid AppCheck token
  because enforcement is disabled`. No es un fallo: es el bloqueo de arriba.
- **Los «desactualizados»** son peticiones sin token de instalaciones anteriores a App Check.
- **El gráfico no separa por app**: suma todas. Lo que dice de qué plataforma viene cada cosa es el
  registro de la pestaña *Apps*, no el gráfico. Los logs de las funciones tampoco dicen la
  plataforma.
- La consola anima a «Registrar las apps restantes» y a aplicar la exigencia: **no hasta que iOS
  atestigüe**. Las dos apps de debug, sin registrar, no cuentan: hablan con `apark-dev`.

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

**Las cuentas se borran desde la app, no desde la consola.** Lo hace la callable `deleteAccount`:
limpia todo lo que la cuenta dejó en Firestore y borra la de Auth lo último. Borrar un usuario desde
*Authentication* en la consola **solo borra la cuenta**, porque no hay ningún trigger de Auth que
reaccione: el único posible vive en `us-central1`, fuera de la UE (ver
[el diseño](specs/012-delete-account/design.md)). Lo que se queda:

- `users/{uid}`.
- Su `uid` en `memberIds` de los vehículos que compartía, y como `ownerId` de los que eran suyos —
  incluidos los compartidos, que se quedan con un dueño que ya no existe.
- Su nombre y su email en `lastLocation.user` de los vehículos que aparcó el último.
- Las invitaciones que creó, hasta que las borre la política TTL.

La callable tampoco sirve para arreglarlo después, porque exige el token de la propia persona con un
login reciente. Si alguna vez hace falta borrar a alguien a mano —que lo pida por email, por
ejemplo—, lo limpio es **hacer en Firestore lo mismo que `planVehicle`** (en
`functions/src/account.ts`) para cada vehículo con su `uid` en `memberIds`, `ownerId` o
`lastLocation.user.uid`; borrar sus `invites` y `users/{uid}`; y solo entonces la cuenta de Auth.
Los 11 usuarios que se borraron de producción el 2026-11-23 no dejaron nada porque ya no tenían
documento ni vehículos: se comprobó antes.

## Limpieza pendiente en el proyecto de producción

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
