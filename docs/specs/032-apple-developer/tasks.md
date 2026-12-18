# Tasks: AparK en iPhone de verdad

- **Spec**: [spec.md](spec.md)
- **Design**: [design.md](design.md)

Media spec son pasos en portales que da Alberto. Lo que verifico yo va marcado al hacerlo; lo que
solo se ve en un iPhone, cuando él lo confirma.

## Fase A — Los portales (Alberto)

- [ ] El formulario de CarPlay, categoría *Parking*. Apuntar la fecha.
- [ ] La clave `.p8` con *Apple Push Notifications*, *DeviceCheck* y *Sign in with Apple* (App ID
  principal: `com.albertomedina.apark`). Guardarla fuera del repositorio, con su *Key ID*.
- [ ] La capacidad *Push Notifications* en el App ID de release.
- [ ] APNs: la clave en *Cloud Messaging* de `apark-dev` y de `apark-617fd`.
- [ ] Auth: el proveedor Apple activado en los dos proyectos, con *Team ID*, *Key ID* y la clave.
- [ ] App Distribution (`apark-617fd`): invitar a la hermana y al amigo al grupo `ios-testers`, y
  registrar sus UDID en el portal (*Devices*).

## Fase B — Firma y reparto

- [ ] `iosApp.entitlements` (Debug) y `iosAppRelease.entitlements` (Release): Sign in with Apple y
  App Attest en `development` / `production`.
- [ ] `CODE_SIGN_ENTITLEMENTS` por configuración en `project.pbxproj`.
- [ ] `Info.plist`: `ITSAppUsesNonExemptEncryption = NO`.
- [ ] `tools/ios/ExportOptions.plist` y `tools/ios/distribute.sh`, con el número de build
  `<versionCode>.<commits>`.
- [ ] `xcodebuild` firmado en Debug y Release; `codesign` muestra los *entitlements* de la IPA.
- [ ] La primera IPA en el iPhone de Alberto: arranca, entra con email y con Google. *(Alberto)*
- [ ] App Attest verifica en las métricas, o se cambia a DeviceCheck y se repite.

## Fase C — Iniciar sesión con Apple

- [ ] `AppleAuthCoordinator`: el nombre, `authorizationCode`, vincular y revocar.
- [ ] Los puentes en `iOSApp.swift` y en `iosMain`; `appleSignInEnabled = true`.
- [ ] `expect val appleSignInAvailable` y `AppleTokenRevoker`.
- [ ] `AuthRepository`: `linkApple` y `reauthenticateWithApple`; `loginWithApple` por
  `toAuthFailure`.
- [ ] `ACCOUNT_EXISTS` (17012) y `APPLE_IN_USE` (17025).
- [ ] `SocialLoginViewModel`: guardar el nombre si estaba vacío; `pendingAppleLink` y su diálogo.
- [ ] *Cuenta*: la fila «Vincular con Apple».
- [ ] Borrar la cuenta: `DeletionProof.Apple`, reautenticar → revocar → `deleteAccount`.
- [ ] Los textos en `values`, `values-en` y `values-fr`.
- [ ] Tests: los códigos, `DeleteAccountUseCase` con Apple y `SocialLoginViewModel`.
- [ ] Compila en Android, iOS-Kotlin y Xcode; los tests pasan.
- [ ] En el simulador: el botón, cancelar sin error y la fila de *Cuenta*.
- [ ] En el iPhone: entrar, ocultar el email, el email con cuenta de Google, vincular, borrar y que
  AparK desaparezca de *Iniciar sesión con Apple*. *(Alberto)*

## Fase D — Los testers y la exigencia

- [ ] La hermana y el amigo con la IPA. *(Alberto)*
- [ ] La release de Xcode del iPhone de Alberto, sustituida por la IPA.
- [ ] 7 días de métricas con ≥ 99 % verificadas en Firestore.
- [ ] Firestore: exigencia encendida en `apark-617fd`. *(Alberto)*
- [ ] *Callables*: `enforceAppCheck` desde `ENFORCE_APP_CHECK`, `functions/.env.apark-617fd`,
  desplegado con `-P prod` cuando Alberto lo pida.

## Cierre

- [ ] `FIREBASE.md`: la cuenta y la clave, App Distribution en iOS, añadir un tester, App Check.
- [ ] `AGENTS.md`: *Known Incomplete* y los avisos nuevos.
- [ ] `ROADMAP.md`: la cuenta hecha, CarPlay pedido, la pregunta 5 cerrada.
- [ ] `CHANGELOG.md`.
- [ ] La spec, «Implementada»; el PR a `main`.
