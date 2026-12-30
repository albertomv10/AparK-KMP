# Google Play — publicar AparK y subir versiones

Lo que hay que hacer en Play Console, en orden, con la respuesta a cada formulario. El porqué está en la
[spec 034](specs/034-google-play/spec.md). Los textos y las imágenes de la ficha, en
[`store/google-play/`](../store/google-play/).

Play Console cambia de sitio las cosas y añade preguntas. Si algo no está aquí, se contesta con el
[inventario de datos](#inventario-de-datos) delante, y se apunta.

| | |
|---|---|
| Paquete | `com.albertomedina.apark` |
| Desarrollador | Alberto Medina Apps, cuenta personal, verificada |
| Contacto | `contacto@aparkapp.es` |
| Política de privacidad | `https://aparkapp.es/privacidad` |
| Eliminar la cuenta | `https://aparkapp.es/eliminar-cuenta` |
| Precio, países, edad | Gratis · solo España · 18 años o más |

## 1. Antes de abrir Play Console

1. **El dominio.** `aparkapp.es`, con renovación automática y un buzón `contacto@`.
2. **Las páginas.** En la consola de Firebase, proyecto `apark-617fd`: *Hosting* → *Comenzar*. Después se
   despliegan y se conecta el dominio, que da los registros DNS que hay que poner donde se compró:

   ```sh
   npx firebase-tools@latest deploy --only hosting -P prod
   ```

   Hasta que el dominio funcione, se ven en `apark-617fd.web.app`. **No subir la app antes**: la dirección de la
   política va dentro.
   En el DNS hay que **borrar el registro A de la página de aparcamiento** del registrador, o Firebase no crea el
   certificado, y no tocar los del correo. Mientras lo crea, el navegador avisa de «sitio no seguro».
3. **Los correos de la cuenta** (verificar el email, cambiar la contraseña). En *Authentication* → *Plantillas*
   → el lápiz → *Personalizar dominio*: `aparkapp.es`, con `no-reply` como remitente y `contacto@aparkapp.es`
   para las respuestas. Da registros DNS y tarda hasta 48 horas.
   **Un dominio solo puede tener un registro SPF.** Si el del buzón ya existe, no se añade otro: se juntan en uno,
   `v=spf1 include:(el del buzón) include:_spf.firebasemail.com ~all`.
   - El nombre que firma los correos es el *nombre público* del proyecto, en *Configuración del proyecto* →
     *General*. Tiene que ser «AparK»; sin él sale `project-` y un número.
   - **Probarlo entero** con una cuenta de email: pedir el correo en la app, abrir el enlace, cambiar la contraseña
     y entrar con la nueva.
4. **La dirección de sus enlaces se queda en `apark-617fd.firebaseapp.com`.** Se intentó cambiar a
   `https://aparkapp.es/__/auth/action` con *Personalizar URL de acción* el 2026-12-29, con el dominio ya conectado, y
   Firebase lo rechaza. La consola solo dice «Se produjo un error»; el motivo, `EMAIL_TEMPLATE_UPDATE_NOT_ALLOWED`,
   está en Google Cloud → *Explorador de registros*, con `protoPayload.serviceName="identitytoolkit.googleapis.com"`.
   Les pasa a más proyectos ([aviso en el foro de Firebase](https://firebase.uservoice.com/forums/948424-general/suggestions/51705265-unable-to-update-action-url-subject-for-email-te)),
   sin causa ni solución publicadas; queda preguntar al soporte de Firebase. No bloquea nada: los enlaces funcionan.
   - Si algún día deja, antes hay que mirar que esa página siga **sin nuestra `Content-Security-Policy`**, que
     bloquearía sus scripts y estilos. No tiene que salir nada:

     ```sh
     curl -sI https://aparkapp.es/__/auth/action | grep -i content-security-policy
     ```

5. **Las funciones.** `cleanupDeletedAccount` tiene que estar en producción antes de prometer el borrado por
   email. Desplegada el 2026-12-30, ella sola; como lleva reintentos, el primer despliegue pide `--force`:

   ```sh
   npx firebase-tools@latest deploy --only functions:cleanupDeletedAccount -P prod --force
   ```

   Las demás se despliegan **cuando aprueben la prueba cerrada**, porque llevan la exigencia de App Check
   (apartado 6).

## 2. Crear la app, y la clave antes que nada

1. *Crear aplicación*: «AparK», español (España), aplicación, gratuita.
2. **La clave de firma, antes de subir nada a una prueba.** Google propone crear una nueva. Con otra clave, los
   móviles que ya tienen AparK por App Distribution no podrían actualizarse, y fallarían Google y el mapa, que
   están registrados con la huella de la nuestra.
   - En *Protegida con Play* → *Protección de Play Store* → *Gestiona la firma de aplicaciones de Play* → **Cambiar
     clave**, y elegir proporcionar una copia de la nuestra, desde un almacén de Java. Si no sale ahí, está al crear
     la primera versión, en *Firma de aplicaciones*.
   - Play Console da `pepk.jar`, la clave de cifrado (`encryption_public_key.pem`) y la orden. Con los dos en
     *Descargas*, esta saca la ruta y el alias de `local.properties` y pide las dos contraseñas, que no se ven al
     escribirlas:

     ```sh
     cd ~/Downloads && java -jar pepk.jar --keystore="$(grep '^RELEASE_STORE_FILE=' ~/AndroidStudioProjects/Apark/local.properties | cut -d= -f2-)" --alias="$(grep '^RELEASE_KEY_ALIAS=' ~/AndroidStudioProjects/Apark/local.properties | cut -d= -f2-)" --output=clave-apark.zip --include-cert --rsa-aes-encryption --encryption-key-path=encryption_public_key.pem
     ```

   - **Antes de subir el zip**, comprobar que lleva la clave buena; y después, que Play Console enseña esa misma
     huella SHA-256, que empieza por `69:3C:3E:4A` y acaba en `88:9E:7A`:

     ```sh
     unzip -p ~/Downloads/clave-apark.zip certificate.pem | openssl x509 -noout -fingerprint -sha256
     ```

   Hecho el 2026-12-29, y la huella coincide.
3. Guardar una copia del almacén y de sus contraseñas fuera del Mac.

## 3. Prueba interna: solo Alberto

Está disponible en minutos y no pasa por revisión. A los testers no se les manda: serían dos enlaces en dos
momentos. Sirve para comprobar lo único que cambia al instalar desde Google Play:

- entrar con Google;
- el mapa, con sus calles;
- aparcar, y que el otro móvil reciba el aviso;
- la alarma del aparcamiento regulado, con la pantalla bloqueada;
- que las peticiones salen verificadas en App Check: en los logs de `getVehicleMembers`, `"app":"VALID"`.

Antes hay que **desinstalar** la app de App Distribution, para que cuente como instalada desde Google Play. Y quien
está en la prueba interna **no puede entrar en la cerrada**: antes tiene que salirse de la interna.

Hecha con la 2.3.0 el 2026-12-30, en dos móviles, y las peticiones salen verificadas. Que Play Console la marque
«Sin revisar» es lo normal: esta prueba no pasa por revisión.

## 4. Los formularios

En *Contenido de la aplicación*, salvo que se diga otra cosa.

### Acceso a la aplicación

*Todas o algunas funciones están restringidas.* Se dan el email y la contraseña de la **cuenta de demostración**,
y estas instrucciones, en inglés:

> On the welcome screens, tap “Skip”. Then tap “I already have an account” and sign in with the email and password.
> The account shares a vehicle with a second test account, so the map, the members and the pending items are not
> empty. No code or second factor is needed.

La cuenta la crea Alberto desde la app de producción, con dos direcciones suyas ya verificadas, un vehículo
compartido entre las dos y aparcado. La contraseña solo se escribe en Play Console.

### Anuncios, noticias, salud, finanzas, Administración pública

No, en todos. Y **ID de publicidad**: no. El manifest de release no pide `AD_ID`; si algún día aparece, lo habrá
metido una librería. Es una declaración aparte, fácil de saltarse, y sin ella no deja enviar nada a revisión.

### Clasificación del contenido

Categoría *Todos los demás tipos de aplicaciones*. Todo que no, salvo tres:

- **¿Los usuarios pueden interactuar o intercambiar contenido, por voz, texto, imágenes o audio?** Sí: los miembros
  de un vehículo ven las notas de los demás.
- **¿Las interacciones pueden limitarse solo a amigos invitados?** Sí: solo se entra con un código.
- **¿Comparte la ubicación física y precisa con otros usuarios?** Sí: la del vehículo aparcado, con sus miembros.

Las que hacen dudar, y son que no: si el contenido de los usuarios es el principal (lo es dónde está el coche), si es
informativa o educativa, y si se puede **bloquear, informar o moderar**. Estas últimas cambiarán si se hace la spec
de normas de uso, y entonces hay que volver a rellenar el cuestionario.

Resultado del 2026-12-30: PEGI 3, con «Interacción de usuarios» y «Ubicación compartida».

### Público objetivo

Solo **18 años o más**. No atrae a niños.

### Seguridad de los datos

- ¿Recoge o comparte datos? **Sí**. ¿Cifrados en tránsito? **Sí**.
- **Métodos de creación de cuentas**: *Nombre de usuario y contraseña* y *OAuth*.
- **Eliminar la cuenta**, y **eliminar algunos datos sin eliminarla**: **Sí** a las dos, con
  `https://aparkapp.es/eliminar-cuenta`. Si a la segunda se contesta que no, la ficha dice que el desarrollador no
  ofrece ninguna forma de pedir que se borren los datos.
- Insignias (revisión de seguridad independiente, UPI): ninguna.
- **¿Se comparten?** No, en ninguno. Google no cuenta como compartir lo que trata un proveedor por nuestra cuenta
  (Firebase) ni lo que la persona envía a propósito a otras (los miembros).
- Ninguno se trata solo de forma efímera: todos se guardan.

| Dato, con el nombre de Google | Obligatorio | Para qué |
|---|---|---|
| Ubicación aproximada y precisa | No | Funciones de la app |
| Nombre | No | Funciones de la app · Gestión de la cuenta |
| Dirección de correo electrónico | Sí | Funciones de la app · Gestión de la cuenta |
| IDs de usuario | Sí | Funciones de la app · Gestión de la cuenta · Análisis |
| Otra información personal: la matrícula | Sí | Funciones de la app |
| Otro contenido generado por el usuario: vehículos, incidencias, vencimientos, mantenimiento | No | Funciones de la app |
| Registros de fallos | Sí | Análisis |
| Diagnóstico | Sí | Análisis |
| IDs de dispositivo u otros: la instalación y los avisos | Sí | Funciones de la app · Prevención del fraude y seguridad |

«Análisis» es la palabra de Google para diagnosticar fallos también. La app no mide el uso.

### Servicio en primer plano

Tipo `systemExempted`. En inglés, porque lo lee una persona:

> **What it does:** AparK lets the user set an alarm for when their paid parking ends. At that time the service
> plays the alarm sound and vibrates until the user stops or snoozes it, or for 10 minutes at most.
> **Why it can't be deferred or interrupted:** it is an alarm the user set for an exact time. If it is late or cut
> off, they may get a parking fine.
> **Who starts it:** the user, by turning on “As an alarm” when they set the end time.

Google puede pedir un vídeo. Se graba en el emulador: poner la hora, bloquear, y que suene.

### Intent de pantalla completa

La alarma de arriba. La app **no** es de relojes ni de llamadas, así que se contesta que su función principal no es
esa: Google no concede el permiso de entrada, y quien lo quiera lo activa en los ajustes. La app ya lo ofrece y
funciona sin él, con la notificación.

`SCHEDULE_EXACT_ALARM` no se declara. La que Google reserva a relojes y calendarios es `USE_EXACT_ALARM`, que no
se usa. La ubicación tampoco: no se pide en segundo plano.

## 5. La ficha

En *Presencia en Google Play* → *Ficha principal*. Español por defecto; inglés y francés, como traducciones.

- Los textos: `titulo.txt`, `descripcion-corta.txt` y `descripcion-completa.txt` de cada idioma.
- `icono.png`, `cabecera.png`, y las cinco capturas de cada idioma.
- Categoría **Mapas y navegación**. Contacto: el email; ni teléfono ni web, que son opcionales.

**Para rehacer las capturas**, con los emuladores arrancados y la app compilada contra ellos (ver
[FIREBASE.md](FIREBASE.md#emuladores-en-local-spec-010)):

```sh
npm --prefix tools run seed
npm --prefix tools run store-demo -- es      # o en, o fr: cambia los datos de idioma
swift tools/store/render-listing.swift CARPETA_CON_LAS_CAPTURAS
```

Son, por orden: el mapa, la hora de fin, los miembros, la lista de vehículos y el historial, en un emulador de
1080×2400, llamadas `es-1.png` … `fr-5.png`. El idioma de la app se cambia con `adb shell cmd locale
set-app-locales com.albertomedina.apark.debug --locales es-ES`.

## 6. La prueba cerrada

**Enviada a revisión por primera vez el 2026-12-30**, con la 2.3.0 (11).

1. *Probar y publicar* → *Prueba cerrada* → crear una versión con el mismo archivo de la prueba interna, con
   *Añadir desde la biblioteca* o promocionándola desde la interna. Subirlo otra vez no vale: su código ya está usado.
2. País: España. Testers: una lista de correos. **Tiene que ser la cuenta de Google que usan en Google Play en ese
   móvil**: Play Store → la foto, arriba a la derecha.
3. **Apagar antes la exigencia de App Check en Firestore**: consola de Firebase, `apark-617fd` → *App Check* →
   *APIs* → *Cloud Firestore*. La madrugada siguiente a subir la 2.3.0, un Android en la red de Google entró con una
   cuenta y App Check rechazó sus 9 llamadas. Si al móvil de quien revisa le pasa lo mismo, verá la app vacía. Las
   reglas siguen protegiendo los datos.
4. **Guardar no la envía**, aunque ya salga un enlace para compartir. Se envía en *Resumen de publicación* → *Enviar
   cambios a revisión*, y está enviada cuando la lista pasa a «Cambios en revisión». Si falta algún formulario, el
   botón sale apagado y la página dice cuál. Google avisa de hasta 7 días o más. **No hace falta tener ya a los
   testers**: la lista de correos se puede ampliar después.
5. Aprobada, **volver a encender la exigencia en Firestore**, y al día siguiente desplegar las funciones, que
   también la llevan. Vigilar la revisión de la versión siguiente: si sale vacía, hay que apagarla para revisar.
6. Mandar el enlace, que solo sale con la prueba ya publicada y puede tardar unas horas. Cada tester lo abre, pulsa
   *Convertirme en tester*, instala, **no se sale en 14 días** y la usa algún día: Google puede alargar la prueba si
   ve poco uso. Quien esté en la prueba interna tiene que salirse antes de ella, o no puede entrar en la cerrada.
7. Hacen falta **12 a la vez, durante 14 días seguidos**. Cuenta el día en que se apunta el duodécimo. Quien se
   sale y vuelve, empieza de cero; por eso conviene tener 15.
8. Después, *Panel de control* → *Solicitar acceso a producción*. Pregunta por los testers, qué dijeron y qué se
   cambió: conviene apuntarlo sobre la marcha.

## 7. Subir una versión

1. Subir la versión en `gradle/libs.versions.toml` **y** en `iosApp/Configuration/Config.xcconfig`. El código de
   versión no se puede repetir nunca, ni en una prueba.
2. Las reglas y las funciones, antes que la app, si han cambiado.
3. Generar el archivo:

   ```sh
   ./gradlew :composeApp:bundleRelease
   ```

   Sale en `composeApp/build/outputs/bundle/release/composeApp-release.aab`.
4. En la prueba que toque, crear una versión, subirlo y escribir las novedades, en los tres idiomas.
   - **El aviso de los símbolos de depuración del código nativo se ignora.** Ese código son dos librerías de Google
     de unos 10 KB, `androidx.graphics.path` y la de DataStore; la app no tiene nada nativo suyo. Lo que sirve para
     leer nuestros fallos, el mapa de R8, ya va dentro del AAB.
5. Si la versión **guarda un dato nuevo**, antes: el inventario, la política en `web/` y *Seguridad de los datos*.

## Atender una petición de borrado

Llega a `contacto@aparkapp.es`. Hay **30 días**, y la respuesta es de una persona, no automática.

1. **Buscar la cuenta** en la consola de Firebase, proyecto `apark-617fd`, *Authentication*, por el email desde el
   que escriben. Si entran con Apple y ocultan su correo, la cuenta tiene uno de `privaterelay.appleid.com`: hay que
   pedírselo.
2. **Responder a la dirección de la cuenta**, no a la que ponga el mensaje, y pedir que confirmen. El remitente de
   un email se puede falsificar; contestar desde ese buzón, no.
3. Al confirmar, **borrar el usuario en *Authentication***. La función `cleanupDeletedAccount` limpia el resto:
   sus vehículos, su nombre en los compartidos, sus invitaciones y sus móviles.
4. **Comprobarlo** en los logs: `Cleaned up after a deleted account`, con su uid. No borrar varios usuarios a la vez
   con un script: el borrado en bloque no dispara la función.
5. Responder que está hecho. Si entraba con Apple, decirle que quite también AparK en *Ajustes → su nombre →
   Iniciar sesión con Apple*: desde la consola no se puede revocar.

**Si solo piden borrar algunos datos**, los pasos 1 y 2 son los mismos. Después se borra a mano en Firestore lo que
digan, y nada más: en un vehículo compartido, lo que han apuntado otros no es suyo.

## Inventario de datos

De aquí salen la política de privacidad y *Seguridad de los datos*. **Si cambia, cambian las tres cosas.**

| Dato | Dónde | Quién lo ve | Cuánto dura |
|---|---|---|---|
| Email, nombre, uid, cómo entra | Firebase Auth y `users` | La persona. Los miembros ven su nombre o, si no tiene, su email | Hasta borrar la cuenta |
| Vehículos: nombre, matrícula, características | `vehicles` | Sus miembros | Hasta que se borran |
| Último sitio, cuándo y quién; hora de fin; plaza habitual | `vehicles` | Sus miembros | Hasta el siguiente aparcamiento |
| Incidencias | `vehicles/{id}/incidents` | Sus miembros | 30 días desde que se resuelven |
| Vencimientos y mantenimiento | `reminders`, `maintenance` | Sus miembros | Hasta que se borran |
| Invitaciones | `invites` | Nadie: solo el servidor | 24 horas de validez, y unos 7 días más |
| Móviles: token de avisos, plataforma, idioma | `users/{uid}/devices` | La persona | 60 días sin abrir la app |
| Qué avisos quiere y qué vehículos silencia | `users` | La persona | Hasta borrar la cuenta |
| Avisos enviados: una clave, sin contenido | `notificationLog` | Nadie | 30 días |
| Fallos, con el uid, el modelo y la versión | Crashlytics | Alberto | 90 días |
| Identificador de instalación de Firebase | Google | Google | Hasta 180 días tras borrarse |
| IP y registros técnicos, con el uid | Firebase Auth, Cloud Functions | Alberto y Google | Unas semanas · 30 días |
| La hora de fin y el aviso, el tema, el último vehículo | Solo en el móvil | La persona | Hasta desinstalar |

- **Dónde**: Firestore, en `eur3`; las funciones, en `europe-west4` y `europe-west1`. Auth, los avisos, Crashlytics
  y el evento que dispara `cleanupDeletedAccount` son globales: salen de la UE.
- **Lo que no hay**: analítica de uso, anuncios, ID de publicidad, contactos, fotos ni ubicación en segundo plano.
- La copia de seguridad de Android y la de iCloud no se llevan nada de la app desde la 2.3.0.
