# Spec: AparK en iPhone de verdad

- **ID**: 032-apple-developer
- **Estado**: Implementada. La exigencia de App Check (fase D), en Firestore desde el 2026-12-29; en las *callables*, a falta de desplegarla
- **Fecha**: 2026-12-17

## Problema / Por qué

En Android, AparK llega a quien la quiera probar: la release se firma y se reparte al grupo `family`
de App Distribution. **En iPhone solo la tiene Alberto**, instalada desde Xcode con la cuenta
gratuita de Apple. Una app firmada así caduca a los siete días y no se puede repartir a nadie más.

La cuenta gratuita bloquea más cosas, y todas llevan tiempo esperando:

- **Iniciar sesión con Apple.** El botón existe, pero está oculto tras `appleSignInEnabled = false`
  porque el target no tiene el *entitlement*. Además, la App Store exige ofrecer Apple, o una opción
  equivalente, a cualquier app que ofrezca Google. Va unido al borrado de una cuenta de Apple, que
  debe volver a autenticar y **revocar el token**. Ese es el criterio 6 de la
  [spec 012](../012-delete-account/spec.md), aplazado desde entonces.
- **La exigencia de App Check.** Android ya llega verificado. Los iPhone mandan un token de relleno
  porque App Attest exige la membresía de pago. Mientras sea así, encender la exigencia dejaría
  fuera a todos los iPhone ([`FIREBASE.md`](../../FIREBASE.md#app-check)). Hoy la protección contra
  el abuso de las *callables* es solo teórica.
- **Las notificaciones push de la fase 4.** En iPhone necesitan una clave de APNs, y esa clave solo
  se crea con la cuenta de pago.
- **CarPlay.** Apple aprueba a mano el permiso para la categoría *Parking*, y tarda. Pedirlo no
  necesita código, y cuanto antes empiece a correr el plazo, mejor
  ([ROADMAP](../../ROADMAP.md), fase 5).

Alberto ha decidido pagar el Apple Developer Program (99 € al año). Esta spec convierte esa cuenta
en lo que desbloquea, antes de empezar las notificaciones.

## Objetivos

- Que la app de iPhone se firme con el equipo de pago y llegue a otros testers por **App
  Distribution**, como la de Android.
- **Iniciar sesión con Apple** en iPhone, con el borrado de esa cuenta como pide la App Store.
- Que los iPhone **atestigüen con App Attest**, y entonces **encender la exigencia de App Check** en
  producción.
- Dejar **la clave de APNs** subida a los dos proyectos de Firebase, lista para la fase 4.
- **Pedir el permiso de CarPlay**.

## No-objetivos

- **Las notificaciones push.** Esta spec solo deja preparada la clave; registrar los móviles y
  enviar avisos es la fase 4.
- **TestFlight y la App Store.** De momento se prueba con pocas personas que no deben esperar a una
  revisión de Apple. TestFlight, la política de privacidad, las etiquetas de privacidad y la ficha de
  la tienda van con la publicación, que sigue esperando (decisión del 2026-11-24).
- **Escribir código de CarPlay.** Solo se pide el permiso.
- **Iniciar sesión con Apple en Android.** Se puede hacer con un flujo web, pero ni la tienda lo
  exige ni hay un caso de uso que lo pida.

## Historias de usuario

- Como **Alberto**, quiero que mi hermana y un amigo prueben en su iPhone cada cambio que haga, el
  mismo día, sin esperar a ninguna revisión de Apple y sin pasar por mi Mac.
- Como **tester con iPhone**, quiero instalar AparK desde la invitación de App Distribution, como en
  Android, y que no caduque a la semana.
- Como **persona con iPhone**, quiero entrar con mi cuenta de Apple, y ocultar mi email si quiero,
  para no crear otra contraseña.
- Como **persona que entró con Apple**, quiero borrar mi cuenta y que AparK pierda el acceso a mi
  Apple ID, para irme del todo.
- Como **Alberto**, quiero que Firebase rechace lo que no venga de mi app, para que nadie me gaste la
  cuota con la configuración sacada del binario.

## Criterios de aceptación

### Cuenta y firma

1. **Dado** el equipo de pago, **cuando** se compila la release de iOS, **entonces** se firma con
   ese equipo y con un App ID que tiene las capacidades que usa esta spec: *Sign in with Apple*,
   *App Attest* y *Push Notifications*. La debug se sigue instalando en el simulador y en el iPhone
   de Alberto desde Xcode.
2. **Dado** un clon nuevo del repositorio, **cuando** alguien sigue `FIREBASE.md`, **entonces** sabe qué piezas del portal de Apple hacen falta y dónde va cada una. Ninguna
   clave privada entra en el repositorio.

### App Distribution

3. **Dado** un iPhone registrado en el portal de Apple, **cuando** su dueño acepta la invitación de
   App Distribution e instala la IPA, **entonces** la app arranca, habla con producción
   (`apark-617fd`) y se puede entrar con email y con Google. No pasa por ninguna revisión de Apple.
4. **Dado** un tester nuevo, **cuando** se le quiere añadir, **entonces** hay un procedimiento escrito
   para conseguir su UDID, registrarlo y generar una IPA que lo incluya.
5. **Dado** un cambio que Alberto quiere probar, **cuando** se reparte, **entonces** subir la IPA es
   un procedimiento escrito y corto, y los testers reciben el aviso de la build nueva.

### Iniciar sesión con Apple

6. **Dado** el iPhone en la pantalla de iniciar sesión o de crear cuenta, **cuando** se mira,
   **entonces** aparece «Continuar con Apple» junto a Google. En Android no aparece.
7. **Dado** que alguien entra con Apple por primera vez, **cuando** termina, **entonces** tiene una
   cuenta con el nombre que Apple le dio, si lo dio, y el email: el real o el de reenvío de Apple.
   El nombre aparece en *Cuenta* y al aparcar.
8. **Dado** que vuelve a entrar con Apple, **cuando** termina, **entonces** entra en la misma
   cuenta, aunque esta vez Apple ya no mande el nombre.
9. **Dado** que cancela la hoja de Apple, **cuando** vuelve a la app, **entonces** no se muestra
   ningún error.
10. **Dado** que el email de Apple ya pertenece a una cuenta de email o de Google, **cuando** entra
    con Apple, **entonces** entra en esa cuenta y Apple queda añadido. A partir de ahí puede entrar
    con cualquiera de los dos. Nunca se crea una segunda cuenta ni aparece un error técnico.
    *Lo hace Firebase solo, sin preguntar (probado el 2026-12-20; ver `design.md`, §6). Si alguna vez
    no puede, la app dice que ya hay una cuenta con ese email y que entre con su método.*
10b. **Dado** una persona con sesión en iPhone que aún no tiene Apple en su cuenta, **cuando** elige
    «Vincular con Apple» en *Cuenta*, **entonces** Apple queda añadido, aunque elija «Ocultar mi
    email». Si ese Apple ID ya es de otra cuenta de AparK, se le dice y no se toca ninguna.
11. **Dado** una persona que entró con Apple, **cuando** borra su cuenta, **entonces** primero
    vuelve a autenticarse con Apple, y al terminar **se revoca el token de Apple**. Su Apple ID deja
    de listar AparK entre las apps que usan «Iniciar sesión con Apple». Con esto se cumple el
    criterio 6 de la spec 012.
12. **Dado** una persona que entró con Apple, **cuando** usa cambiar el email o la contraseña,
    **entonces** la app no le ofrece algo que no puede hacer: es la misma situación que con Google.

### App Check

13. **Dado** una IPA de App Distribution, **cuando** usa la app, **entonces** sus peticiones llegan
    **verificadas** a Firestore y a las *callables* de producción, y la consola de App Check lo
    refleja.
14. **Dado** que casi todas las peticiones llegan verificadas, en el umbral que fije el diseño,
    **cuando** se enciende la exigencia en producción, **entonces** la app sigue funcionando en
    Android y en iPhone. Una petición sin token válido se rechaza.
15. **Dado** el orden de [`FIREBASE.md`](../../FIREBASE.md#app-check), **cuando** se enciende,
    **entonces** es servicio a servicio y queda documentado qué está encendido, desde cuándo y cómo
    se apaga si algo falla.

### APNs y CarPlay

16. **Dado** la cuenta de pago, **cuando** termina esta spec, **entonces** hay una clave de APNs
    subida a `apark-dev` y a `apark-617fd`, y `FIREBASE.md` dice dónde vive y quién la renueva.
17. **Dado** el formulario de CarPlay de Apple, **cuando** termina esta spec, **entonces** la
    solicitud está enviada para la categoría *Parking*, y el ROADMAP recoge la fecha y la respuesta
    cuando llegue.

### Documentación

18. **Dado** `AGENTS.md`, `FIREBASE.md` y el ROADMAP, **cuando** termina esta spec, **entonces** ya no
    dicen que algo espera a la cuenta de Apple si ya no espera. Lo que siga pendiente lo dicen con su
    motivo nuevo.

## Quién hace cada cosa

La mitad de esta spec no es código: son pasos en portales que solo puede dar Alberto, con su cuenta.

| Paso | Quién |
|------|-------|
| Pagar la cuenta y esperar a que Apple la active | Alberto |
| App IDs, capacidades, clave de APNs, clave de Sign in with Apple y formulario de CarPlay, en el portal de Apple | Alberto, con instrucciones paso a paso |
| Registrar los iPhone de los testers en el portal de Apple, y el grupo de iOS en App Distribution | Alberto, con instrucciones |
| Consola de Firebase: el proveedor Apple, el registro de App Attest, la clave de APNs y la exigencia | Alberto, con instrucciones; lo que se pueda comprobar por el MCP de Firebase, yo |
| Entitlements, `appleSignInEnabled`, revocación, ajustes de Xcode, documentación y tests | Yo |
| Probar Apple, la IPA y App Check en un iPhone real, el suyo y el de un tester | Alberto |

## Preguntas abiertas

1. **Los identificadores.** La cuenta de pago está activa desde el 2026-12-18 y **conserva el Team
   ID** `7669724259`, el mismo que ya lleva `DEVELOPMENT_TEAM`. Así que el registro de la app de iOS
   en Firebase y en Google Sign-In no cambia. Queda la debug: usa otro *bundle id*
   (`com.albertomedina.apark.debug`) y habla con `apark-dev`. ¿Necesita su propio App ID con
   *Sign in with Apple*, para poder probarlo contra desarrollo?
2. ~~**¿TestFlight o App Distribution?**~~ → **App Distribution**, decidido el 2026-12-18. Los
   testers son pocos y fijos (Alberto, su hermana y un amigo) y tienen que probar cada cambio sin
   esperar a una revisión de Apple; registrar dos UDID es poco trabajo. TestFlight queda para cuando
   la app esté cerca de las tiendas. Queda abierto: ¿se sube a mano o desde el CI?
3. **App Attest en una IPA *ad hoc*.** Apple documenta el entorno de producción para la App Store y
   TestFlight. ¿Lo usa también una IPA *ad hoc*, y Firebase la acepta? Si no, la alternativa es
   DeviceCheck, que funciona en cualquier iPhone con la app firmada por un equipo de pago y necesita
   una clave `.p8`.
4. **El número de build.** `CURRENT_PROJECT_VERSION` va atado al `versionCode` de Android (8 hoy). Con
   un cambio al día, ¿se reparten varias builds con el mismo número, o cada una sube el suyo?
5. **El primer inicio con Apple.** Apple solo da el nombre la primera vez. ¿Dónde se guarda:
   `users/{uid}.name` y el `displayName` de Auth? ¿Y si viene vacío?
6. ~~**Una cuenta que ya existe con el mismo email.**~~ → **Se vinculan**, decidido el 2026-12-18:
   al entrar con Apple se pide entrar con el método original y se le añade Apple (criterio 10), y
   *Cuenta* ofrece «Vincular con Apple» para quien oculta su email (criterio 10b). Queda para el
   diseño cómo saber el método original y si *Cuenta* enseña los métodos vinculados.
7. **La revocación.** Firebase la ofrece desde el cliente (`revokeToken(withAuthorizationCode:)`), y
   necesita configurar el proveedor Apple con su clave en cada proyecto. ¿Se revoca en el cliente
   antes de llamar a `deleteAccount`, o dentro de la función? ¿Y qué pasa si falla la revocación y
   el borrado no?
8. **La exigencia de App Check.** ¿En qué servicios: Firestore, *callables* y Auth? ¿Con qué umbral y
   tras cuánto tiempo? ¿Qué pasa con la release instalada desde Xcode en el iPhone de Alberto, que
   no atestigua? ¿Se encienden también en `apark-dev`, con tokens de depuración?
9. ~~**La versión.**~~ → **Esta spec no sube la versión.** La 2.1.0 llega con las notificaciones
   (fase 4). Si una subida necesita otro número de build, se resuelve en la pregunta 4.

## Fuera de alcance

- La fase 4: registrar los móviles en FCM, los permisos de notificaciones, las preferencias y los
  avisos.
- La App Store: la ficha, las capturas, la política de privacidad publicada y las etiquetas de
  privacidad.
- El código de CarPlay y el *spike* del widget de iOS.
- Iniciar sesión con Apple en Android.
- **La barra de estado de iOS sobre el azul**, que puede salir oscura (pendiente de la
  [spec 031](../031-redesign/spec.md)). Se puede meter aquí si se quiere, porque también es Swift,
  pero no depende de la cuenta.
