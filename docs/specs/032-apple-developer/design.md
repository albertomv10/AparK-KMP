# Design: AparK en iPhone de verdad

- **Spec**: [spec.md](spec.md) — aprobada
- **Tareas**: [tasks.md](tasks.md)
- **Rama**: `feature/apple-developer`, que sale de `main` con el #67.

## Contexto

Alberto ha pagado el Apple Developer Program. La cuenta está activa desde el 2026-12-18 y conserva el
Team ID `7669724259`, el que ya lleva `DEVELOPMENT_TEAM`. Esta spec convierte la cuenta en lo que
desbloquea:
- repartir la app de iPhone a su hermana y a un amigo;
- iniciar sesión con Apple, con su borrado;
- App Check de verdad en los iPhone;
- la clave de APNs, para la fase 4;
- pedir el permiso de CarPlay.

Ya decidido con Alberto:
- **App Distribution**, no TestFlight: los testers son pocos, fijos, y prueban cada cambio sin
  revisión.
- Si el email ya tiene cuenta, **se vincula**. Y *Cuenta* ofrece «Vincular con Apple».
- **No sube la versión**: la 2.1.0 llega con las notificaciones.

Lo que dijo la exploración:
- **Apple está casi hecho.**
  - `AppleAuthCoordinator.swift` ya pide `fullName` y `email`, con su nonce.
  - `FirebaseAuthRepository.loginWithApple` ya crea la credencial `apple.com`.
  - `SignInProvider.APPLE` ya existe, y *Cuenta* ya explica «gestionado por Apple».
  - **Lo que falta:**
    - el *entitlement*;
    - `appleSignInEnabled = true`;
    - el nombre: Swift no lo pasa a Kotlin;
    - el caso de que el email ya tenga cuenta;
    - vincular Apple desde *Cuenta*;
    - reautenticar y revocar al borrar.
- **Borrar la cuenta:**
  - `DeleteAccountUseCase` reautentica según `DeletionProof`, que tiene `Password` y `Google`, y
    después llama a la *callable* `deleteAccount`;
  - `DeleteAccountViewModel` decide por `SignInProvider`.
- **App Check, en `iOSApp.swift`:** usa `AppCheckDebugProviderFactory` en debug y `AppAttestFactory`
  en release. No hay ningún `.entitlements` en el proyecto.
- **La firma:** Xcode firma de forma automática con el equipo en Debug y en Release. El CI compila con
  `CODE_SIGNING_ALLOWED=NO`, así que los *entitlements* no le afectan.
- **Las *callables*** son `onCall({ region })`, sin `enforceAppCheck`.
- **App Attest y las IPA *ad hoc*:**
  - Apple documenta que TestFlight, la App Store y Enterprise usan producción.
  - Para *ad hoc* manda el *entitlement*, pero hay un informe en sus foros de una IPA *ad hoc* que
    se comporta como el *sandbox* pese al *entitlement*.
  - Firebase **no acepta** tokens del *sandbox*.
  - **Es un riesgo real**, y el diseño trae su salida: DeviceCheck.

## Las preguntas abiertas de la spec

### 1. La debug y su App ID
- Firma automática. Al añadir los *entitlements*, Xcode registra las capacidades en los App ID de
  `com.albertomedina.apark` y de `com.albertomedina.apark.debug`.
- Así Apple también se prueba con la debug, contra `apark-dev`.
- **Dos ficheros de *entitlements***, puestos en `CODE_SIGN_ENTITLEMENTS` por configuración:
  - **`iosApp/iosApp/iosApp.entitlements`** (Debug): `com.apple.developer.applesignin = [Default]` y
    App Attest en `development`;
  - **`iosApp/iosApp/iosAppRelease.entitlements`** (Release): lo mismo, con App Attest en
    `production`.
- **APNs** (`aps-environment`) entra en la fase 4, con su código. Ahora solo se activa la capacidad
  *Push Notifications* en el App ID, en el portal.

### 2. App Distribution: un script local, no el CI
- **`tools/ios/distribute.sh`** hace todo el reparto:
  - `xcodebuild archive` (Release, `-allowProvisioningUpdates`);
  - `-exportArchive` con `tools/ios/ExportOptions.plist`, método *release-testing* (*ad hoc*) y firma
    automática;
  - `firebase appdistribution:distribute` con la app de iOS de `apark-617fd`, al grupo `ios-testers`,
    con notas que dicen la rama y el commit.
- **Con `-allowProvisioningUpdates`**, Xcode regenera el perfil *ad hoc* con todos los iPhone
  registrados: añadir un tester es registrar su UDID y volver a ejecutar el script.
- **El CI no lo hace:** necesitaría el certificado de distribución y su contraseña en los secretos,
  para tres personas. Se puede hacer cuando llegue TestFlight.
- **Repartir es enviar a otras personas**, así que el script lo lanza Alberto, o yo cuando me lo pida
  en cada ocasión.
- **Añadir un tester**, documentado en `FIREBASE.md`:
  1. se le invita al grupo;
  2. abre el email en su iPhone y registra el dispositivo;
  3. App Distribution manda el UDID, y Alberto lo registra en el portal (*Devices → +*);
  4. se ejecuta el script.

### 3. App Attest en la IPA *ad hoc*
- **Se intenta primero App Attest**, con el *entitlement* de producción. La primera IPA lo dice: o
  aparece «verificada» en las métricas de *App Check*, o aparece «no válida» con `Decoding App
  Check token failed` en los logs.
- **Si falla, DeviceCheck.**
  - `AppAttestFactory` pasa a una fábrica que devuelve `DeviceCheckProvider`. El SDK ya la trae:
    `DeviceCheckProviderFactory`.
  - En Firebase se registra DeviceCheck con la clave `.p8`.
  - Una IPA *ad hoc* está firmada para distribución, así que DeviceCheck usa su servidor de
    producción.
- **Cuándo se vuelve a App Attest:** cuando llegue TestFlight, que Apple garantiza en producción.
- **Lo que se pierde con DeviceCheck:** prueba que es un iPhone de verdad, no que el binario sea el
  genuino. Para tres testers, es suficiente.

### 4. El número de build
- El script fija `CURRENT_PROJECT_VERSION=<versionCode>.<commits>`, por ejemplo `8.412`, solo en esa
  build, desde la línea de órdenes.
- `CFBundleVersion` admite hasta tres enteros separados por puntos.
- `Config.xcconfig` no cambia, y sigue atado al `versionCode` de Android. Cada reparto se distingue y
  siempre crece.

### 5. El nombre de Apple
- **`AppleAuthCoordinator`** devuelve también `givenName` y `familyName`, que solo llegan la primera
  vez. El *callback* a Kotlin pasa a `(idToken, nonce, fullName, authorizationCode)`.
- **`SocialLoginViewModel`:** si `users/{uid}.name` está vacío y llega un nombre, llama a
  `userRepository.updateName`.
  - `propagateUserProfile` ya lo copia al `displayName` de Auth y a los vehículos.
- **Si Apple no da nombre**, queda vacío, como hoy con una cuenta de email: la app ya enseña el email
  en su lugar, y *Cuenta* deja ponerlo.

### 6. Una cuenta que ya existe con el mismo email

> **Cambiado tras probarlo en el iPhone (2026-12-20).** El diseño suponía que Firebase respondería
> *account-exists-with-different-credential* (17012), y no lo hace. Firebase vincula solo cuando las
> dos formas de entrar son de confianza para ese email, y **Apple siempre lo es**: verifica el email
> de cada Apple ID. Google lo es para `@gmail.com`, y una contraseña lo es con el email verificado.
> Alberto entró con Apple, compartiendo su gmail, en una cuenta de Google, y quedó vinculada sin
> preguntar. Fuente: *Verified email addresses* en `firebase.google.com/docs/auth/users`.

- **Lo que hace Firebase al entrar con Apple con un email que ya tiene cuenta:**
  - Google con gmail, o contraseña verificada: **vincula** Apple a esa cuenta.
  - Google con otro dominio, o contraseña sin verificar: Apple **sustituye** a ese método. La cuenta
    y sus datos siguen, pero ese método deja de servir para entrar.
  - «Ocultar mi email»: el email es otro, así que se crea **una cuenta nueva**. Para unirla a la de
    siempre está «Vincular con Apple», en *Cuenta*.
- **Se quitan el diálogo y el vínculo pendiente** (`PendingAppleLink`, que volvía a abrir la hoja de
  Apple al llegar a las pestañas): era un camino que Firebase no recorre.
- **Queda `AuthFailureReason.ACCOUNT_EXISTS` con un mensaje genérico**: «Ya hay una cuenta de AparK
  con este email. Entra con el método con el que la creaste». Ahora llega, por ejemplo, al entrar con
  Google con un email de empresa que ya entró con Apple. Por eso `loginWithGoogle` también pasa por
  `toAuthFailure`.
- ***Cuenta* → «Vincular con Apple»** (criterio 10b):
  - es una fila que solo sale en iOS y si `providerData` no incluye `apple.com`;
  - usa la misma hoja y el mismo `linkWithCredential`;
  - si Apple ya es de otra cuenta, el error 17025 (*credential already in use*) se mapea a
    `APPLE_IN_USE`: «Ese Apple ID ya está en otra cuenta de AparK».
- **En `common`:**
  - `AuthRepository.linkApple(idToken, nonce): Result<Unit>`;
  - `expect val appleSignInAvailable: Boolean`, que en iOS vale `appleSignInEnabled` y en Android
    `false`, para la fila.

### 7. Reautenticar y revocar al borrar
- **`DeletionProof.Apple(idToken, nonce, authorizationCode)`** y
  `AuthRepository.reauthenticateWithApple`.
- **La revocación, en el cliente y antes de la *callable*:**
  - `Auth.auth().revokeToken(withAuthorizationCode:)` desde Swift, con un puente nuevo,
    `iosAppleRevoker`, porque gitlive no lo tiene;
  - en `common`, `AppleTokenRevoker` (`expect`/`actual`, que en Android no hace nada).
  - **El orden:** reautenticar → revocar → `deleteAccount`.
  - **Si falla la revocación**, no se borra nada y se pide reintentar: Apple exige revocar.
  - **Si falla el borrado** con el token ya revocado, reintentar vuelve a pasar por Apple: una
    autorización nueva da otro código, así que no hay estado roto.
- **En la consola de Firebase:** el proveedor Apple de cada proyecto necesita el *Team ID*, el *Key
  ID* y la clave privada de *Sign in with Apple*. Revocar no funciona sin ellos.

### 8. La exigencia de App Check
- **Solo en producción.** En `apark-dev` los tokens de depuración son uno por instalación, y no
  protege nada que importe.
- **Qué servicios:**
  - **Firestore**, que se enciende en la consola;
  - **las *callables***, en el código:
    - `enforceAppCheck` en las cuatro, desde `functions/src/index.ts`;
    - el valor sale de un `.env.apark-617fd` versionado con `ENFORCE_APP_CHECK=true`, y vale
      `false` por defecto: en `apark-dev` y en el emulador.
- **Auth queda fuera:** su App Check está en otra fase de producto y no es lo que se abusa.
- **El umbral:** **7 días** con los iPhone ya en la IPA, y **≥ 99 % de peticiones verificadas** en
  *App Check → Firestore → Supervisión*. Las «no válidas» que queden deben ser instalaciones viejas
  conocidas.
- **La release instalada desde Xcode en el iPhone de Alberto se sustituye por la IPA** antes de
  empezar a contar.
- **El orden:** se enciende Firestore y se observa un día; después se despliegan las *callables*.
- **Volver atrás:** apagarla en la consola (Firestore) o `ENFORCE_APP_CHECK=false` y desplegar
  (*callables*).
- **`FIREBASE.md`** apunta las fechas.

## Una sola clave `.p8`, para tres servicios

> Al final fueron dos: ver «Lo que cambió al construirlo».
- Alberto crea en el portal **una clave** con *Apple Push Notifications*, *DeviceCheck* y *Sign in
  with Apple*, esta última con el App ID de release como principal.
- Se sube a los dos proyectos de Firebase:
  - como clave de APNs;
  - en el proveedor Apple de Auth;
  - y, si hace falta, en DeviceCheck.
- **Vive fuera del repositorio**, en el llavero o en el gestor de contraseñas de Alberto. Apple solo
  deja descargarla una vez.
- `FIREBASE.md` dice dónde se usa cada copia.

## Ficheros que cambian

**iOS**
- `iosApp/iosApp/iosApp.entitlements` y `iosAppRelease.entitlements`, nuevos.
- `iosApp/iosApp.xcodeproj/project.pbxproj`: `CODE_SIGN_ENTITLEMENTS` por configuración.
- `AppleAuthCoordinator.swift`:
  - el nombre y `authorizationCode`;
  - un modo «vincular» que reutiliza el flujo;
  - el revocador.
- `iOSApp.swift`: los puentes nuevos y, si hace falta, el cambio a DeviceCheck.
- `Info.plist`: `ITSAppUsesNonExemptEncryption = NO`. Así cada IPA se exporta sin preguntar por la
  exportación de cifrado; la app solo usa HTTPS.

**Kotlin**
- `iosMain/.../AppleSignInButton.ios.kt`: `appleSignInEnabled = true` y la firma nueva del
  *provider*.
- Un puente para vincular y revocar, junto a `GoogleAuthBridge.kt`.
- `domain/repository/AuthRepository.kt`: `linkApple` y `reauthenticateWithApple`.
- `data/repository/FirebaseAuthRepository.kt`:
  - esas dos funciones;
  - `loginWithApple` pasa por `toAuthFailure`;
  - los códigos 17012 y 17025.
- `domain/auth/AuthFailure*`: `ACCOUNT_EXISTS` y `APPLE_IN_USE`.
- `presentation/auth/social/SocialLoginViewModel.kt`: el nombre y el mensaje de `ACCOUNT_EXISTS`.
- `presentation/account/`:
  - `AccountScreen` y `AccountViewModel`: la fila «Vincular con Apple»;
  - `DeleteAccountScreen`: el botón de Apple;
  - `DeleteAccountViewModel`: los eventos de Apple.
- `domain/usecase/DeleteAccountUseCase.kt`: `DeletionProof.Apple` y la revocación.
- `composeResources/values{,-en,-fr}/strings.xml`: los textos nuevos, sin escapar apóstrofos.

**Backend**
- `functions/src/index.ts`: `enforceAppCheck` desde `ENFORCE_APP_CHECK`.
- `functions/.env.apark-617fd`: nuevo.

**Reparto**
- `tools/ios/distribute.sh` y `tools/ios/ExportOptions.plist`, nuevos.

**Documentación**
- `docs/FIREBASE.md`:
  - la cuenta de Apple, la clave `.p8` y dónde va cada copia;
  - App Distribution en iOS y cómo añadir un tester;
  - App Check: el proveedor de iOS, la exigencia y sus fechas.
- `AGENTS.md`:
  - fuera de *Known Incomplete* Apple y App Check;
  - los avisos nuevos: el nombre de Apple solo la primera vez, el reintento al vincular, revocar
    antes de borrar, y App Attest en *ad hoc*.
- `ROADMAP.md`: la cuenta de Apple, hecha; CarPlay pedido, con su fecha; la pregunta 5, cerrada.
- `CHANGELOG.md`.
- La spec: `design.md` y `tasks.md`.

## Fases y quién hace qué

**Fase A — Los portales (Alberto, con mis instrucciones paso a paso, ya)**
1. El formulario de CarPlay (*Parking*).
2. La clave `.p8` con los tres servicios, y sus copias en Firebase:
   - APNs en `apark-dev` y `apark-617fd`;
   - el proveedor Apple activado en Auth de los dos proyectos, con *Team ID*, *Key ID* y la clave.
3. En App Distribution de `apark-617fd`: el grupo `ios-testers` (ya creado por Alberto), e invitar a su hermana y a su amigo
   para que registren sus iPhone.

**Fase B — Firma y reparto (yo; Alberto lo prueba)**
- Los *entitlements*, `Info.plist` y el script.
- Primera IPA en el iPhone de Alberto: arranca, entra con email y con Google, y se ve si App Attest
  verifica. Si no, DeviceCheck y otra IPA.
- Commit cuando Alberto la confirme.

**Fase C — Iniciar sesión con Apple (yo; Alberto lo prueba en debug y en la IPA)**
- Entrar, el nombre, el email que ya tiene cuenta, «Vincular con Apple», borrar y revocar.
- Commit tras su prueba.

**Fase D — Los testers y la exigencia (los dos, con calendario)**
- Hermana y amigo con la IPA.
- 7 días de métricas.
- Firestore se enciende en la consola (Alberto).
- Las *callables*, con su despliegue a producción (yo, cuando él lo pida, con `-P prod`).
- **El PR** puede abrirse al acabar C. La exigencia es configuración y un `.env`. Si los 7 días se
  alargan, ese último cambio va en el PR de la fase 4, y se dice en este.

## Verificación

**Lo que compruebo yo:**
- `testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`, con tests nuevos:
  - la traducción de 17012 y 17025 en `toAuthFailure`;
  - `DeleteAccountUseCase` con `DeletionProof.Apple`: revoca antes de borrar, y no borra si la
    revocación falla. Con *fakes*;
  - `SocialLoginViewModel`: guarda el nombre solo si estaba vacío, y abre el vínculo pendiente tras
    entrar.
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y `xcodebuild` firmado, Debug y Release.
- `codesign -d --entitlements -` sobre la `.app` exportada: deben aparecer Apple y App Attest en
  producción.
- `npm --prefix functions run build`, y `tools/` con sus tests.
- Por el MCP de Firebase:
  - que `users/{uid}` de una cuenta de Apple tiene nombre y email;
  - los logs de las *callables*: ya no aparece `Decoding App Check token failed` desde la IPA.
- En el simulador, sin la cuenta de Apple real: que el botón aparece, que cancelar no da error y la
  fila de *Cuenta*. El simulador no completa un inicio con Apple sin un Apple ID dentro.

**Lo que prueba Alberto**, en su iPhone y en el de su hermana:
- instalar la IPA desde la invitación;
- entrar con Apple, también con «Ocultar mi email»;
- entrar con Apple con un email que ya tiene cuenta de Google;
- «Vincular con Apple» desde *Cuenta*;
- borrar una cuenta de Apple de prueba y comprobar en *Ajustes → Apple ID → Iniciar sesión con
  Apple* que AparK ha desaparecido;
- las métricas de *App Check* en la consola.

## Lo que cambió al construirlo

- **Dos claves `.p8`, no una.** El App ID de debug tiene que tener Sign in with Apple como
  **principal**: agrupado con el de release, Xcode no firma la debug («APPLE_ID_AUTH could not be
  determined»). Una clave de Sign in with Apple va con un App ID principal, así que hay una segunda,
  «AparK debug», solo para el proveedor Apple de `apark-dev`.
- **No hay `appleSignInAvailable` ni `AppleTokenRevoker`**: los sustituye una interfaz, `AppleAuth`
  (`domain/auth`), con `IosAppleAuth` y `AndroidAppleAuth` inyectadas por Koin. La misma hoja sirve
  para entrar, vincular, reautenticar y revocar.
- **Sin diálogo para el email que ya tiene cuenta**: Firebase vincula Apple solo (§6).
- **Una cuenta con Apple vinculado se confirma con Apple en iPhone**, aunque entrara con Google o
  contraseña, para poder revocar. En Android, que no tiene Apple, se confirma con su otro método y no
  se revoca; una cuenta solo de Apple pide hacerlo desde un iPhone.
- **App Attest verificó a la primera** en la IPA y en la release desde Xcode, una vez registrado el
  proveedor: DeviceCheck no hizo falta (§3).

Sources:
- [Apple forums — App Attest production entitlement not honoured for ad-hoc distributed build](https://developer.apple.com/forums/thread/845265)
- [Firebase — App Check con App Attest en iOS](https://firebase.google.com/docs/app-check/ios/app-attest-provider)
