# Design: AparK en Google Play

- **Spec**: [spec.md](spec.md)
- **Estado**: Aprobado (2026-12-29)
- **Tareas**: [tasks.md](tasks.md)

## Contexto

La meta es mandar cuanto antes el enlace de la **prueba cerrada**. El 31 de diciembre Alberto reúne correos
de testers. A ellos no se les pide pasar por la prueba interna: serían dos enlaces en dos momentos. Esa la usa
solo él, para comprobar la app instalada desde Google Play.

Lo que se encontró al mirar el código:

- La app no lleva analítica ni anuncios, y el manifest de release no pide el identificador de publicidad.
- Crashlytics recibe el uid de la persona (`setUserId`), así que sus informes son datos personales.
- `allowBackup="false"` no basta: desde Android 12 no impide pasar los datos de un móvil a otro.
- En iPhone, la copia de iCloud también se lleva el identificador de la instalación.
- Firebase tiene desde hace poco un disparador de «cuenta borrada» para funciones de 2.ª generación.

## Las páginas

- Carpeta nueva **`web/`**: HTML y CSS sin JavaScript, sin cookies y sin nada cargado de fuera.
- Dos documentos en tres idiomas, con enlaces entre ellos: `/privacidad`, `/en/privacy`, `/fr/confidentialite`;
  y `/eliminar-cuenta`, `/en/delete-account`, `/fr/supprimer-compte`. `/` lleva a la política.
- **Firebase Hosting**, con el dominio **`aparkapp.es`**, que compra Alberto. Mientras se conecta, las páginas se
  ven en la dirección gratuita del proyecto. En desarrollo, el sitio de `apark-dev`.
- El dominio lleva también el correo: **`contacto@aparkapp.es`**, un buzón, y **`no-reply@aparkapp.es`**, el
  remitente de los correos de Firebase Auth, solo en producción. Un dominio admite un único registro SPF, así que
  el del buzón y el de Firebase van juntos.
- Se despliega a mano, `--only hosting`, y `-P prod` para la de verdad.
- **Los enlaces de los correos de Firebase Auth** se abren en ese mismo sitio, en `/__/auth/action`. Se quedan en
  `apark-617fd.firebaseapp.com`: Firebase rechaza el cambio a `aparkapp.es` (`EMAIL_TEMPLATE_UPDATE_NOT_ALLOWED`), sin
  explicarlo. Nuestra CSP rompería esa página, pero Firebase no se la pone
  a `/__/auth/`: comprobado en `apark-dev`, así que la regla de `firebase.json` se queda para todo el sitio.
- **La política** dice qué se guarda, para qué, quién lo ve, cuánto dura y cómo se borra, más lo que exige el
  RGPD: responsable, base legal, derechos, reclamación ante la AEPD y transferencias fuera de la UE. Y lo que
  exige Google Maps: que la app lo incluye, con enlaces a sus condiciones y a su privacidad.
- Se escribe a partir de un **inventario de datos** que también sirve para el formulario de Google Play. Va en
  `docs/GOOGLE-PLAY.md`.

## Borrar la cuenta sin la app

- La página pide un email a la dirección de AparK, **desde el correo de la cuenta**.
- El remitente de un email se puede falsificar, así que Alberto responde a esa dirección y espera a que
  confirme. Con eso, la borra en la consola de Firebase, en *Authentication*.
- **Función nueva, `cleanupDeletedAccount`** (`onUserDeleted`): al desaparecer una cuenta, por la vía que sea,
  limpia lo que dejó, con el mismo código que `deleteAccount`. Con reintentos, porque ya no hay cuenta desde la
  que repetirlo.
- Resuelve de paso un pendiente de `AGENTS.md`: hoy, borrar a alguien desde la consola deja sus datos.
- `account.ts` separa lo que borra los datos (`deleteAccountData(uid)`) de la comprobación de la sesión. Cuando
  la app borra una cuenta, la función salta después y no encuentra nada que hacer.
- El disparador es **global**: el evento, con el uid y el email, no se queda en la UE. La política lo cuenta.
- El emulador lo admite desde `firebase-tools` 15.34.1, y en `tools/` hay la 15.28.1: se sube.
- *Descartado*: un script en el Mac, que necesitaría una credencial capaz de saltarse todas las reglas.

## La app, 2.3.0 (11)

- ***Cuenta***: un grupo «Acerca de», entre los avisos y «Cerrar sesión», con «Política de privacidad», que abre
  el navegador en el idioma de la app, y «Licencias».
- **Entrada**: el enlace a la política, bajo los dos botones. Toda cuenta nueva pasa por esa pantalla, también
  las de Google y Apple.
- **Verificar el email**: la página de Firebase pide ahora pulsar «Completar verificación»; abrir el enlace ya no
  basta. La app lo dice, con el nombre del botón en cada idioma.
- **Licencias**: pantalla nueva, sin barra de pestañas, que funciona sin conexión.
  - Un JSON escrito a mano, `files/licenses/licenses.json`, agrupado por proyecto: AndroidX, Compose, Kotlin,
    Koin, Firebase, Google Maps, gRPC, las librerías de iPhone, las fuentes y json-car-list.
  - Una comprobación en la CI falla si entra una librería de Android que ningún grupo cubre.
  - En iPhone, además, el texto que Google Maps obliga a enseñar, a través de un puente en Swift.
  - *Descartado*: un plugin que la genere. Es otra dependencia y no ve las librerías de iPhone.
- **Copias de seguridad**: en Android, `allowBackup="false"` y unas `dataExtractionRules` que excluyen todo
  también al pasar de un móvil a otro. En iPhone, el fichero de ajustes queda fuera de la copia. Se pierde solo
  el tema elegido: lo demás está en Firestore.

## Play Console

- **`docs/GOOGLE-PLAY.md`**: los pasos en orden, la respuesta a cada formulario, cómo se atiende un borrado y cómo
  se sube una versión.
- **La clave**: Google crea una por defecto. Hay que cambiarla por la nuestra **antes de subir nada a una
  prueba**, o los móviles con la app de App Distribution no podrían actualizarse. La exporta y la sube Alberto.
- **Una sola clave** para firmar y para subir. Google recomienda dos; se puede separar más adelante sin que lo note
  nadie.
- **La ficha**, en es, en y fr, en `store/google-play/`: título, descripciones, icono de 512, cabecera de
  1024×500 y cinco capturas por idioma. Las capturas salen del emulador, con los datos de la semilla.
- **La cuenta de demostración**, en producción, con dos cuentas de prueba que comparten un vehículo. Las crea
  Alberto desde la app; la contraseña solo se escribe en Play Console.
- **Servicio en primer plano y pantalla completa**: se declaran. Google puede pedir un vídeo de la alarma: se graba
  en el emulador. Qué pide para `systemExempted` no está en su ayuda, y se ve al llegar.

## App Check y quien revisa

- En la prueba interna, solo con Alberto: entrar con Google, el mapa, los avisos y la alarma con la app **instalada
  desde Google Play**, y sus peticiones verificadas en los logs.
- Si las revisiones de Google salen rechazadas, él apaga la exigencia en Firestore mientras duran y la enciende
  después. Se prefiere a pedir menos garantías a todos los móviles, todo el tiempo.

## Riesgos

- **La revisión de la prueba cerrada no depende de nosotros.** Google avisa de hasta 7 días o más.
- **La clave**, si se sube la app antes de cambiarla. Es el primer paso de la guía.
- **`onUserDeleted` está en beta.** Si falla en `apark-dev`, queda la versión de 1.ª generación.
- **Si el dominio caduca**, dejan de funcionar la política y los correos. Renovación automática activada.
- **El nombre.** En `apark.es` hay un parking con recogida, A.Park. Alberto mira la OEPM antes de publicar.
- **Las licencias no bloquean.** Si algo se alarga, salen en la versión siguiente.

## Fases

1. `tasks.md`, y la app: enlaces, licencias y copias de seguridad.
2. La función y las páginas, en `apark-dev`.
3. `docs/GOOGLE-PLAY.md`, la ficha y las capturas.
4. Alberto lo prueba; documentación y PR.
5. Producción: páginas y funciones, y el archivo de la 2.3.0.
6. Play Console: la clave, la prueba interna solo con Alberto, los formularios y **enviar la prueba cerrada**.
7. Los testers, los 14 días y la petición de acceso a producción.

Las fases 1 a 3 son mías. El dominio hace falta para la 5: la dirección de la política va dentro de la app.

## Verificación

**Yo:**
- Tests: el JSON de licencias se lee, y cada idioma tiene su enlace. `tools`: la limpieza de una cuenta.
- Emuladores: borrar una cuenta desde fuera de la app deja lo mismo que borrarla desde ella. Con un vehículo
  compartido, uno propio, invitaciones y móviles.
- Android: pasar los datos a otra instalación con `bmgr` y comprobar que empieza sin sesión y con otro
  identificador. Actualizar de la 2.2.0 a la 2.3.0 sin perder la sesión.
- Las páginas, en móvil y escritorio, en claro y oscuro, sin peticiones a otros sitios.
- El archivo para Google Play: firma, proyecto, permisos y versión.

**Alberto:**
- Los textos de la política y de la ficha, antes de publicarlos.
- *Cuenta* y la entrada, en Android y en iPhone.
- La app instalada desde Google Play.
