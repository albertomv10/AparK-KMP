# Tasks: AparK en iPhone de verdad

- **Spec**: [spec.md](spec.md)
- **Design**: [design.md](design.md)

Media spec son pasos en portales que da Alberto. Lo que verifico yo va marcado al hacerlo; lo que
solo se ve en un iPhone, cuando él lo confirma.

## Fase A — Los portales (Alberto)

- [x] El formulario de CarPlay, categoría *Parking*: enviado el 2026-12-18.
- [x] La clave `.p8` con *Apple Push Notifications*, *DeviceCheck* y *Sign in with Apple* (App ID
  principal: `com.albertomedina.apark`). Guardarla fuera del repositorio, con su *Key ID*.
- [ ] La capacidad *Push Notifications* en el App ID de release.
- [x] APNs: la clave en *Cloud Messaging* de `apark-dev` y de `apark-617fd`.
- [x] Auth: el proveedor Apple activado en los dos proyectos, con *Team ID*, *Key ID* y la clave.
- [ ] App Distribution (`apark-617fd`): invitar a la hermana y al amigo al grupo `ios-testers`, y
  registrar sus UDID en el portal (*Devices*).

## Fase B — Firma y reparto

- [x] `iosApp.entitlements` (Debug) y `iosAppRelease.entitlements` (Release): Sign in with Apple y
  App Attest en `development` / `production`.
- [x] `CODE_SIGN_ENTITLEMENTS` por configuración en `project.pbxproj`.
- [x] `Info.plist`: `ITSAppUsesNonExemptEncryption = NO`.
- [x] `tools/ios/ExportOptions.plist` y `tools/ios/distribute.sh`, con el número de build
  `<versionCode>.<commits>`.
- [x] `xcodebuild` firmado (el archivo de Release); `codesign` muestra Apple y App Attest en producción.
- [x] La primera IPA, 2.0.0 (8.175), en el iPhone de Alberto: arranca y funciona. *(Alberto, 2026-12-20)*
- [x] App Attest verifica en las métricas de Firestore (100 % tras registrar el proveedor): no hace falta DeviceCheck.
- [x] Registrar App Attest para *IOS AparK RELEASE* en App Check de `apark-617fd`. *(Alberto)*

## Fase C — Iniciar sesión con Apple

- [x] `AppleAuthCoordinator`: el nombre, `authorizationCode`, vincular y revocar.
- [x] Los puentes en `iOSApp.swift` y en `iosMain`; `appleSignInEnabled = true`.
- [x] `AppleAuth` (interfaz en `domain/auth`, `IosAppleAuth` y `AndroidAppleAuth`), que sustituye a `appleSignInAvailable` y `AppleTokenRevoker`.
- [x] `AuthRepository`: `linkApple` y `reauthenticateWithApple`; `loginWithApple` por
  `toAuthFailure`.
- [x] `ACCOUNT_EXISTS` (17012) y `APPLE_IN_USE` (17025).
- [x] `SocialLoginViewModel`: guardar el nombre si estaba vacío; un mensaje genérico para `ACCOUNT_EXISTS`. El diálogo y el vínculo pendiente se quitaron tras la prueba: Firebase vincula Apple solo (ver `design.md`, §6).
- [x] *Cuenta*: la fila «Vincular con Apple».
- [x] Borrar la cuenta: `DeletionProof.Apple`, reautenticar → revocar → `deleteAccount`.
- [x] Los textos en `values`, `values-en` y `values-fr`.
- [x] Tests: `DeleteAccountUseCase` con Apple y `LinkAppleUseCase`. Los códigos 17012 y 17025 se traducen en una función privada del repositorio, y los ViewModels no tienen tests en el proyecto (necesitarían un `FirebaseUser`): se comprueban en el iPhone.
- [x] Compila en Android, iOS-Kotlin y Xcode; los tests pasan.
- [x] En el simulador: el botón, cancelar sin error y la fila de *Cuenta*. Cubierto en el iPhone, que además completa el inicio.
- [x] En el iPhone: entrar, ocultar el email, el email con cuenta de Google, vincular, borrar y que
  AparK desaparezca de *Iniciar sesión con Apple*. *(Alberto)*

## Fase D — Los testers y la exigencia

- [ ] La hermana y el amigo con la IPA. *(Alberto)*
- [x] La release de Xcode del iPhone de Alberto, sustituida por la IPA. Al final no hacía falta: la release desde Xcode también verifica (`"app":"VALID"`, 2026-12-20).
- [x] 7 días de métricas con ≥ 99 % verificadas en Firestore.
- [x] Firestore: exigencia encendida en `apark-617fd`, el 2026-12-29. *(Alberto)*
- [x] *Callables*: `enforceAppCheck` desde `ENFORCE_APP_CHECK`, en `functions/.env.apark-617fd`, con su test.
- [ ] *Callables*: desplegadas con `-P prod` cuando Alberto lo pida, desde el 2026-12-30.

## Cierre

- [x] `FIREBASE.md`: la cuenta y las dos claves, App Distribution en iOS, añadir un tester, App Check y el plan de la exigencia.
- [x] `AGENTS.md`: *Known Incomplete* y los avisos nuevos.
- [x] `ROADMAP.md`: la cuenta hecha, CarPlay pedido, la pregunta 5 cerrada.
- [x] `CHANGELOG.md`.
- [x] La spec, «Implementada» salvo la fase D; el PR a `main`. La exigencia irá en otro PR cuando pasen los 7 días.
