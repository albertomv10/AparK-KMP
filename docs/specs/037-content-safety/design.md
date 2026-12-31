# Design: Normas de uso y denunciar

- **Spec**: [spec.md](spec.md) · **Tareas**: [tasks.md](tasks.md)
- **Estado**: Aprobado por Alberto el 2026-12-31
- **Versión**: 2.4.0

## Contexto

En AparK, lo que escribe una persona lo ven los demás miembros del vehículo, y Google Play pide para eso unas normas
que se acepten y una forma de denunciar. La [spec](spec.md) está aprobada: normas al
entrar, denunciar a **personas**, sin «Bloquear», códigos sin usar anulados cuando alguien sale, y el aviso con una
alerta de Google Cloud. Tiene que estar en los móviles de los testers **antes de pedir el acceso a producción**.

### Qué autoriza aprobar este plan

- **Sí**: guardar esto como `design.md`, escribir `tasks.md`, crear la rama `feature/content-safety` desde `main`,
  programar, probar con los emuladores locales y hacer commits locales de lo que yo pueda comprobar. La carpeta deja
  de estar en `main`: la otra sesión que la usa verá la rama.
- **No, se pide aparte**: push y PR, desplegar (también en `apark-dev`), tocar las consolas y publicar.

## Enfoque

Cuatro piezas que casi no se tocan entre sí: una puerta en `TabShell`, una hoja con su función en el servidor, un
disparador que anula códigos, y páginas y documentos. Nada de lo nuevo es obligatorio para la 2.3.0.

## Datos y reglas

| Dónde | Qué | Quién escribe |
|---|---|---|
| `users/{uid}.terms` | `{version: int, acceptedAt: timestamp}` | Su dueño |
| `reports/{id}` | `reason`, `comment`, `reporterId`, `reporterEmail`, `reportedId`, `reportedName`, `vehicleId`, `vehicleName`, `placeName`, `createdAt`, `expiresAt` (+90 días) | Solo el servidor |
| El móvil (DataStore) | `terms_accepted_{uid}`: la versión aceptada con esa cuenta | La app |

- **`firestore.rules`**: en `users`, `terms` se valida **solo cuando cambia**, como `name`: `version` entero positivo y
  `acceptedAt == request.time`. `reports`, `allow read, write: if false`, como `notificationLog`.
- **`firestore.indexes.json`**: política TTL en `reports.expiresAt`, como las otras cuatro. Se borra a los 90 días, con
  hasta un día de margen. `deleteAccountData` no toca `reports`: por eso sobrevive a que se elimine una cuenta.

## Las normas en la app

- **La versión es una constante**, `TERMS_VERSION = 1`, en `domain/terms/`. Un cambio importante es subirla, y por tanto
  una versión nueva de la app. Corregir una errata en la web no la cambia.
- **La puerta vive en `TabShell`**, no es un destino nuevo: es el único sitio por el que pasan email, Google, Apple y
  quien ya tenía la sesión abierta. Va **después** de crear las tres pilas y de atender `PendingVehicleOpen`, y antes de
  `BackHandler`, `NotificationPrompt` y el `Scaffold`. Así, un aviso tocado deja su vehículo preparado y aparece al
  aceptar, sin código para eso.
- **`TermsViewModel`** (`presentation/terms/`), con tres estados: comprobando, abierta y pendiente.
  1. Si el móvil ya sabe que esa cuenta aceptó esta versión, abre. Sin red y sin parpadeo: es el caso de cada arranque.
  2. Si no lo sabe, pregunta **al servidor** (`get(Source.SERVER)`), con 10 segundos como máximo, sobre el fondo liso.
     Eran 3 en el plan: probándolo, un móvil lento recién encendido no llegaba y entraba sin verlas.
     No vale la caché: puede no saber que se aceptó en otro móvil.
  3. Aceptadas: lo apunta y abre. Sin aceptar: enseña la pantalla. **Sin respuesta: deja pasar**, y vuelve a preguntar
     cuando la app vuelve a primer plano (`LifecycleStartEffect`, que ya está ahí).
- **Al aceptar no se espera a la escritura**, porque sin red no termina nunca: se apunta en el móvil, se abre y se
  escribe con `set(merge)`, que sirve también si falta el documento. Si el servidor la rechaza, se borra lo apuntado y
  se pregunta otra vez en el siguiente arranque. Con el móvil sin red, `acceptedAt` es la hora en que llega.
- **Cerrar sesión** usa `SignOutUseCase`; `SessionViewModel` hace el resto.
- **Leerlas**: enlace en `EntryScreen` y fila en *Cuenta* → «Acerca de», con el mismo patrón que `privacy_policy_url`.

**El texto de la pantalla** (se desplaza; los botones quedan fijos abajo):

> **Antes de empezar** — En AparK, lo que escribes lo ven los demás miembros del vehículo. Para usarla, acepta las normas:
> · Es para mayores de 18 años.
> · Nada de amenazas, insultos, odio, contenido sexual o ilegal, ni datos privados de otros.
> · No la uses para vigilar a una persona.
> · Si alguien no cumple, denúncialo en *Miembros*. Respondemos en 72 horas como máximo.
>
> [Leer las normas completas] · También hemos actualizado la [política de privacidad].
> **Aceptar y continuar** / Cerrar sesión

En inglés, «Terms of use», y en francés, «Conditions d'utilisation»: son las palabras que busca quien revisa.

## Denunciar

- **El menú «⋯»** (`MemberItem`, en `VehicleDetailScreen.kt`): sale en toda fila que no sea la mía. Las opciones las da
  una función pura, `memberActions(row, isOwner)`: el dueño ve las tres; los demás, solo «Denunciar».
- **`presentation/report/`**: `ReportMemberSheet` y `ReportMemberViewModel`, con la forma de `RegulatedParkingSheet`.
  Reutiliza `AparkFormSheet`, `AparkChoiceChip`, `DraftTextField` y `FieldCounter`. Si falla, la hoja sigue abierta con
  lo escrito y lo dice.
- **Enviada**, la misma hoja cambia de contenido y ofrece «Quitar a Edu del vehículo» o «Salir del vehículo», que lanzan el
  `ActionRequested` de hoy, con sus diálogos.
- **`ReportReason`** (`domain/model/`), con código en texto: `harassment`, `hate`, `sexual`, `private_data`,
  `surveillance`, `impersonation`, `other`. `MemberRepository.reportMember` y `ReportMemberUseCase`.

**El texto de la hoja:**

> **Denunciar a Edu** · Tiguan — Por algo que ha escrito o por cómo usa AparK.
> Motivo: *los siete chips* · Comentario (opcional): «Si es por un texto, di dónde está»
> La leerá Alberto Medina, que hace AparK. A la otra persona no se le avisa. — **Enviar denuncia**
>
> **Denuncia enviada** — Te responderemos en 72 horas como máximo, en el email de tu cuenta.

## Servidor

- **`reportMember`** (`functions/src/report.ts`), callable con `CALLABLE`. Comprueba que las dos personas son miembros,
  lee el vehículo y el perfil, copia los nombres (`displayNameOf`), guarda y escribe **una línea** en el registro:
  `Member reported`, con el motivo y el id, sin nombres, uid ni comentario. Devuelve `ok` o `not-member`.
- **`reportPlan.ts`**, sin imports: motivos, validación (280 caracteres; «Otra cosa» exige comentario) y el documento.
- **`revokeInvitesOnLeave`**, `onDocumentUpdated` en `vehicles`: si `memberIds` pierde a alguien, borra los códigos sin usar.
  Vale también para quien sigue en la 2.3.0 y para `deleteAccount`, porque no depende de la app.
  - **Solo borra los creados antes de ese cambio** (`createdAt` ≤ `updateTime`). Si no, el dueño que quita a alguien y
    crea enseguida un código vería morir el nuevo. La decisión, en `invitePlan.ts`, sin imports.
  - Tarda unos segundos. Cerrar también ese hueco sería pasar «quitar» y «salir» a funciones del servidor, que dejarían
    de ir sin conexión y no arreglarían la 2.3.0. No compensa.

## La alerta

Una por proyecto, creada **a mano en la consola** por Alberto, con los pasos y los textos para pegar en
`docs/FIREBASE.md`. La dirección de correo no se escribe en el repositorio.

- Filtro: `resource.type="cloud_run_revision" AND jsonPayload.message="Member reported"`.
- Etiquetas extraídas: `reason` y `reportId`. El correo lleva el motivo y el enlace al documento en la consola.
- Se puede versionar como JSON y crearla desde Cloud Shell. Son dos alertas que no cambiarán casi nunca: no compensa.
- Dos denuncias en menos de 5 minutos dan un solo correo: el procedimiento dice mirar **toda** la colección.

## Páginas y documentos

- **`web/`**: `normas.html`, `en/terms.html` y `fr/conditions.html`, enlazadas desde el pie de todas. Se actualizan la
  política (qué se guarda, quién lo lee, interés legítimo, 90 días) y «eliminar la cuenta» (qué se conserva).
- **«Atender una denuncia»**, en `docs/GOOGLE-PLAY.md`: recibirla, encontrar los textos (`reportedBy` en incidencias,
  `createdBy` en el historial; los vencimientos no dicen de quién son), quitarlos, avisar, suspender y responder.
  - **Suspender no echa al momento**: el pase de Firebase ya emitido vale hasta una hora. Si corre prisa, se quita
    además a la persona de `memberIds`, y si era la dueña, se pasa antes la propiedad.
  - **Hay que borrar sus `devices`**, o seguiría recibiendo avisos del vehículo con la cuenta suspendida.
  - Si quien denuncia entró con Apple y oculta su email, Apple solo entrega correos de remitentes registrados. Hay que
    dar de alta `contacto@aparkapp.es` en Apple Developer, y vale también para las peticiones de borrado.
- **Google Play**: inventario, *Seguridad de los datos* (el fin de seguridad, en el contenido y en nombre, email e ID,
  que la denuncia también lleva), instrucciones de acceso, y el cuestionario **cuando la 2.4.0 esté en la prueba**.
  Antes de cada envío, borrar `terms` de la cuenta de demostración.
- `AGENTS.md`, `DATA-MODEL.md`, `NAVIGATION.md`, `FIREBASE.md`, `ROADMAP.md` y `CHANGELOG.md`.

## Archivos principales

| Archivo | Cambio |
|---|---|
| `presentation/navigation/TabShell.kt` | La puerta |
| `presentation/terms/`, `presentation/report/` | Nuevos |
| `presentation/vehicledetail/VehicleDetailScreen.kt` | El menú y «Salir del vehículo», también en su diálogo |
| `UserRepository`, `MemberRepository`, `SettingsRepository` y sus implementaciones; `SharedModule.kt` | Leer y aceptar, denunciar, lo apuntado en el móvil |
| `functions/src/` | `report.ts`, `reportPlan.ts`, `invitePlan.ts`, `invites.ts`, `index.ts` |
| `firestore.rules`, `firestore.indexes.json`, `web/`, `strings.xml` (3) | Lo de arriba |
| `tools/seed-emulators.ts` | Alberto con las normas aceptadas y Edu sin aceptar, para ver los dos casos |
| `libs.versions.toml`, `Config.xcconfig` | 2.4.0 (12) |

## Riesgos

- **App Check y la revisión de Google.** `reportMember` nace con la exigencia puesta en producción. Si al móvil de quien
  revisa le falla, como ya pasó, verá «no se ha enviado». Antes de enviar la 2.4.0 se decide si se apaga mientras tanto.
- **Que la alerta deje de funcionar sin avisar.** Se prueba en los dos proyectos con una denuncia de verdad, y se repite
  con cada versión que toque las funciones.
- **Nadie limita cuántas denuncias manda una persona.** Solo puede denunciar a quien comparte vehículo con ella; si
  pasara, se suspende su cuenta.

## Fases

1. **Servidor**: reglas, índices, funciones y sus tests.
2. **Normas**: puerta, pantalla y enlaces.
3. **Denunciar** y «Salir del vehículo».
4. **Páginas y documentos**, y la versión.
5. *Con permiso aparte*: `apark-dev` con su alerta → prueba de Alberto → PR → producción, en este orden: reglas e índices,
   funciones, web, alerta, y por último las apps.

## Verificación

**Yo**
- `npm run test:rules --prefix tools`: `terms` válido, inválido y ausente (la 2.3.0); nadie lee ni escribe `reports`;
  `reportPlan` e `invitePlan`; que los motivos coinciden en Kotlin y TypeScript; `appCheck.test.ts` cubre la callable.
- `:composeApp:testDebugUnitTest`: la decisión de la puerta, `memberActions` y cuándo se puede enviar.
- `assembleDebug`, `compileTestKotlinIosSimulatorArm64`, `xcodebuild` del simulador y `tools/check-versions.sh`.
- Con los emuladores, en Android e iPhone: entrar con Edu y aceptar; cerrar sesión desde la puerta; tocar un aviso con la
  puerta delante; aceptar y arrancar sin red; denunciar como dueño y como miembro, con y sin red; quitar a alguien y
  probar su código, y uno creado justo después; letra a 2.0; los tres idiomas.
- Las páginas, en el emulador de Hosting.

**Alberto**
- Los textos de las normas, de la pantalla y de la hoja, y cómo se ven en su iPhone y su Xiaomi.
- En `apark-dev`: que llega el correo, y el procedimiento entero, midiendo cuánto tarda en salir la cuenta suspendida.
- En producción: una denuncia de prueba entre las dos cuentas de demostración.
