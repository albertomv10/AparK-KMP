# Spec: Normas de uso y denunciar

- **ID**: 037-content-safety
- **Estado**: Aprobada · [diseño](design.md) · [tareas](tasks.md)
- **Fecha**: 2026-12-30

## Problema / Por qué

En AparK, lo que escribe una persona lo ven los demás miembros del vehículo. Hoy la app no tiene normas que
aceptar ni forma de denunciar un texto o a alguien, y así se ha contestado en el cuestionario de clasificación de
Google Play.

La prueba cerrada se envía tal como está ([spec 034](../034-google-play/spec.md)). Esto se construye durante sus
14 días, para tenerlo **antes de pedir el acceso a producción**.

### Lo que dicen las tiendas

| | Qué pide |
|---|---|
| **Google**, [la política][ugc] | Que se acepten unas normas **antes** de crear contenido, que definan y prohíban lo inadecuado, y una moderación proporcionada al tipo de contenido, que incluye denunciar y bloquear desde la app |
| **Google**, [su explicación][ugc-help] | Que las normas estén separadas de la política de privacidad y no se puedan saltar; que denunciar y bloquear sean funciones distintas y bien rotuladas, con el formato que le vaya bien a cada app; y actuar cuanto antes |
| **Apple**, [regla 1.2][apple] | Denunciar y responder a tiempo, bloquear, un contacto publicado y, además, **un filtro** previo de lo que se publica |

### Lo que interpreto yo

- **AparK entra en la definición de Google**: contenido que puede ver «al menos un subconjunto de los usuarios».
  La política no exceptúa los grupos privados.
- **Bloquear podría no ser obligatorio.** El ejemplo de comunidad cerrada solo pide poder denunciar «contenido y
  usuarios», y el que pide bloquear habla de mensajes directos y menciones, que aquí no hay. Pero la regla general
  y la explicación sí lo piden. Lo decidido está en [Por qué no hay «Bloquear»](#por-qué-no-hay-bloquear).

### Qué texto ven los demás

| Texto | Quién lo escribe | ¿Se sabe quién? |
|---|---|---|
| El nombre de la persona, o su email si no tiene | Ella | Sí |
| Nombre, matrícula, marca y modelo del vehículo | El dueño | Sí |
| Incidencia: su nombre, si es personalizada, y la nota | Cualquier miembro | **Sí**, y no se puede editar |
| Historial: su nombre, si es «Otro», el taller y la nota | Cualquier miembro | A medias: quién lo apuntó, no quién lo editó después |
| Vencimiento: su nombre, si es «Otro», y la nota | Cualquier miembro | **No** |
| El nombre de la plaza habitual | Cualquier miembro | **No** |

Los nombres salen también en las notificaciones; las notas, no. No hay fotos, ni chat, ni nada público, y en un
vehículo solo se entra escribiendo un código, que solo puede crear su dueño.

## Objetivos

- Que nadie use la versión nueva sin haber aceptado unas **normas de uso** cortas.
- Que cualquier miembro pueda **denunciar a otro**, por lo que escribe o por cómo usa AparK, sin salir de la app, y
  que alguien responda.
- Que **salir de un vehículo o quitar a alguien** separe de verdad, y que se entienda que sirve para eso.
- Que Alberto pueda atender una denuncia **él solo**, desde la consola de Firebase, con unos pasos escritos.

## No-objetivos

- Un botón «Bloquear» ni una lista de personas bloqueadas.
- Un «Denunciar» en cada incidencia, vencimiento o intervención: se denuncia a la persona.
- Un panel de administración, o moderar con más gente.
- Revisar los textos antes de que se publiquen, ni con filtros ni con IA.
- Mediar entre los miembros: AparK no decide quién tiene razón ni de quién es un vehículo.

## Historias de usuario

- Como **miembro de un vehículo**, quiero denunciar a quien escribe notas ofensivas para que alguien
  las quite.
- Como **miembro**, quiero denunciar a quien usa el coche para saber dónde estoy, y dejar de compartirlo con esa
  persona en el mismo momento.
- Como **dueño**, quiero que a quien he quitado no le sirva un código que ya tenía.
- Como **Alberto**, quiero enterarme de una denuncia y tener claro qué hacer con ella.

## Criterios de aceptación

### Las normas

1. **Dado** cualquier navegador, sin iniciar sesión, **cuando** se abre `https://aparkapp.es/normas`, **entonces** se
   leen en español, inglés o francés, en una página distinta de la política de privacidad, y dicen:
   - que AparK es para mayores de 18 años;
   - qué no se permite: amenazas y acoso, odio, contenido sexual, cualquier cosa que ponga en peligro a menores,
     lo ilegal, hacerse pasar por otro, publicar datos privados de alguien y **usar AparK para vigilar a una
     persona**;
   - cómo se denuncia, que se responde en un máximo de **72 horas** y qué puede pasar: quitar el texto, avisar,
     suspender o eliminar la cuenta;
   - cómo se deja de compartir con alguien: salir del vehículo o, si es tuyo, quitar a esa persona;
   - el contacto, también para quien no tiene cuenta, y que ante un peligro hay que llamar al 112.
2. **Dada** una cuenta que no las ha aceptado, nueva o de antes, y entre con email, Google o Apple, **cuando** entra
   en la app, **entonces** ve una pantalla con dos casillas, «Tengo 18 años o más y acepto las normas de uso» y «He leído
   la política de privacidad», cada una con el enlace a su página, y dos salidas: continuar, que pide las dos, o cerrar
   sesión. No llega al mapa sin marcarlas.
3. **Dada** esa pantalla, **cuando** se acepta, **entonces** queda guardado en la cuenta qué versión y cuándo, y no
   vuelve a salir en ningún móvil hasta que las normas cambien de forma importante. Si se venía de tocar un aviso,
   se abre ese vehículo.
4. **Dado** un móvil sin conexión, **cuando** se acepta, **entonces** se entra igual. Si no se puede saber si ya se
   aceptaron, se deja pasar y se pregunta más tarde: nadie se queda sin ver dónde está su coche por esto.
5. **Dada** la app, **cuando** abro la pantalla de entrada o *Cuenta* → «Acerca de», **entonces** puedo leer las normas.

### Denunciar

6. **Dado** un vehículo con más de un miembro, **cuando** abro *Miembros* → «⋯» en la fila de cualquiera que no sea yo,
   **entonces** encuentro «Denunciar». Hoy ese menú solo lo ve el dueño; pasa a verlo cualquiera, y quien no es dueño
   solo encuentra eso. Es el único sitio.
7. **Dado** «Denunciar», **cuando** se abre la hoja, **entonces** dice a quién se denuncia, que puede ser **por algo que ha
   escrito o por cómo usa AparK**, y pide un motivo:
   - contenido ofensivo; datos privados de alguien; vigila a alguien; se hace pasar por otra persona;
   - u «Otra cosa», que obliga a contarlo. Con los demás, el comentario es opcional, de hasta 280 caracteres, y
     sugiere decir dónde está el texto, si es por uno.
8. **Dada** la hoja, **entonces** dice antes de enviar que la leerá el equipo de AparK y que a la otra persona no se le avisa.
   **Cuando** se envía, dice que ha llegado y que habrá respuesta en 72 horas, en el email de la cuenta.
9. **Dada** una denuncia recién enviada, **entonces** la app ofrece **dejar de compartir**, como paso aparte y opcional: al
   dueño, quitar a esa persona; a los demás, salir del vehículo. Son los diálogos que ya hay.
10. **Dada** una denuncia, **cuando** se guarda, **entonces** lleva el motivo, el comentario, quién denuncia y su email para
    contestarle, a quién, y el vehículo, con el nombre que tenían en ese momento la persona, el vehículo y su plaza.
    Los copia el servidor, no la app. **No copia las notas**, ni la ubicación, ni la matrícula.
11. **Dada** una denuncia, **entonces** la persona denunciada no recibe ningún aviso, ninguna app puede leer las
    denuncias, ni siquiera la de quien la puso, y **se borra sola a los 90 días**, aunque una de las dos personas
    elimine su cuenta.
12. **Dada** una denuncia, **cuando** llega, **entonces** Alberto recibe en minutos un correo con el motivo y dónde mirarla,
    **sin** nombres ni el comentario.
13. **Dado** un móvil sin conexión, **cuando** denuncio, **entonces** la app dice que no se ha enviado y conserva lo
    escrito.
14. **Dado** el procedimiento escrito, **cuando** se prueba entero en `apark-dev`, **entonces** permite confirmar que
    se ha recibido, encontrar lo que esa persona ha escrito en el vehículo, quitarlo, avisarla, suspender su cuenta
    y contar la decisión a los dos, sin decir quién denunció. Con la cuenta suspendida, la persona no puede volver a
    entrar, y se ha medido cuánto tarda en salir de la app.
15. **Dados** los tres idiomas, **entonces** «Denunciar» no se confunde con reportar una avería. En inglés y en francés
    *Report* y *Signaler* ya son los botones de las incidencias: aquí se nombra a la persona, «Report this person» y
    «Signaler cette personne».

### Dejar de compartir con alguien

16. **Dado** un código de invitación sin usar, **cuando** alguien deja de ser miembro, porque lo quitan o porque sale,
    **entonces** ese código deja de valer. Hoy sigue sirviendo hasta 24 horas, y quien lo tuviera podría volver,
    aunque la app dice que hace falta «un código nuevo».
17. **Dado** un miembro que no es el dueño, **cuando** mira *Miembros*, **entonces** lee «Salir del vehículo» donde hoy
    pone «Quitar de mi lista», que no deja claro que se deja de compartir. El diálogo lo explica igual.

### Convivencia y publicación

18. **Dado** un móvil con la 2.3.0, **entonces** sigue aparcando y escribiendo sin aceptar nada: las reglas no lo
    exigen, porque dejaría de funcionar. Exigirlo puede esperar a que nadie la use, como el tipo de vehículo en
    la [spec 026](../026-vehicle-type-on-create/spec.md).
19. **Dadas** las denuncias y la aceptación, **cuando** se comparan con la política de privacidad y con el inventario de
    datos, **entonces** están en los dos, con quién las ve y cuánto duran.
20. **Dada** la persona que revisa la app, **cuando** sigue las instrucciones de acceso, **entonces** encuentra las normas,
    «Denunciar» y cómo dejar de compartir con alguien.
21. **Dada** la prueba cerrada, **cuando** se pide el acceso a producción, **entonces** los testers ya tienen esta
    versión, la 2.4.0.

## Por qué no hay «Bloquear»

Decidido por Alberto el 2026-12-30. En AparK solo se coincide con alguien **dentro de un vehículo**, y ahí solo se
entra con un código que da su dueño. No hay búsqueda de personas, ni mensajes, ni nada público. Así que lo que un
bloqueo haría en otra app aquí ya existe:

| Si la otra persona… | Basta con | ¿Puede volver? |
|---|---|---|
| está en un vehículo tuyo | quitarla | Solo si le das otro código. Con el criterio 16, tampoco con uno de antes |
| es la dueña, o está en el de un tercero | salir tú | Solo si aceptas tú otro código |

Lo que no cubre es quedarse en el coche de un tercero sin coincidir con esa persona. Un bloqueo tampoco lo
arreglaría: los dos seguirían viendo dónde está aparcado.

**A Google se le contesta lo que hay**: en el cuestionario, denunciar y moderar pasan a «sí», y bloquear sigue en «no»
salvo que la pregunta incluya expresamente quitar a alguien o salir. En las instrucciones de acceso se explica por
qué. Si aun así lo pidieran, lo más pequeño sería una lista de personas cuyo código no se acepta en tus vehículos
(tamaño S), y saldría en otra versión.

## Preguntas abiertas

### Decidido (Alberto, 2026-12-30)

- **Las normas** se aceptan en una pantalla al entrar, una vez por cuenta, también en las de antes.
- **Se denuncia a personas**, no texto a texto. El coste: si alguien borra una nota antes de que Alberto la mire, se
  pierde, porque la denuncia no la copia. Y un vencimiento no dice quién lo escribió, así que hay que suponerlo;
  a cambio, cualquier miembro puede borrarlo.
- **Bloquear** no se hace, por lo que se explica arriba.
- **Los códigos sin usar** se anulan cuando alguien deja de ser miembro. Si el código era para otra persona, hay que
  crear otro.
- **El plazo** publicado es de 72 horas, y se intenta en 24.
- **No se guarda** quién escribe los vencimientos ni quién edita el historial.
- **Una denuncia** se conserva 90 días.
- **El aviso** es una alerta de Google Cloud que manda un correo, la opción A de abajo.

### Decidido al ver la app hecha (Alberto, 2026-12-31)

- **AparK habla como equipo**: la app y las páginas dicen «el equipo de AparK», no un nombre. La política de privacidad
  sí nombra al responsable, porque el RGPD lo pide (art. 13.1.a).
- **Los motivos pasan de siete a cinco**: «Contenido ofensivo» sustituye a acoso, insultos y contenido sexual, que para
  unas notas sobre un coche era exagerado. La pantalla de entrada también lo resume. El detalle se queda en la
  página de las normas, porque ahí Google exige definirlo y prohibirlo; una lista de motivos no la pide.

- **La pantalla de entrada son dos casillas**, normas y política, con los enlaces, en vez de un resumen de las normas. La
  política se **lee**, no se acepta: informa, y aceptarla parecería un consentimiento, que el RGPD trata aparte. El coste:
  lo que las normas prohíben solo se ve al abrir el enlace.

### Cómo se entera Alberto de una denuncia

La denuncia se guarda siempre en Firestore. Esto es solo el aviso:

| Opción | Qué hay que montar | Lo malo |
|---|---|---|
| **A. Alerta de Google Cloud** que manda un correo a la dirección que se diga | Una alerta en la consola de cada proyecto. La función solo escribe una línea en su registro. Sin contraseñas ni proveedor nuevo | El correo tiene el formato de Google. Como mucho uno cada 5 minutos y 20 al día. Gratis al menos hasta el 2027-09-01; el precio anunciado son 0,35 $ al mes |
| **B. Un correo que mande nuestra función** | Un servicio de envío, o el buzón de `contacto@`, y su contraseña guardada en Google | Si la contraseña caduca o cambia, deja de avisar sin que se note |
| **C. Una notificación de AparK** en su móvil | Decirle al servidor cuál es su cuenta | Se pierde con un gesto, y necesita su sesión abierta |
| **D. Un mensaje de Telegram** | Un bot y su contraseña | Otra empresa por medio, y habría que contarlo en la política |
| **E. Mirarlo cada día** | Nada | Con 72 horas de plazo, depende de acordarse |

Elegida **la A**: llega al correo igual que la B, y es lo que menos hay que montar y mantener. Con la aplicación de
Google Cloud en el móvil, la misma alerta puede llegar también como notificación. La B solo compensa si se quiere
además un acuse de recibo automático a quien denuncia; aquí ya lo da la pantalla.

Fuentes: [las alertas sobre registros][alertas], [sus límites][limites] y [su precio][precio]. La extensión de Firebase que
mandaba correos no es opción: [cierra el 2027-03-31][extensiones].

### Para el diseño

- Cómo se crea la alerta en los dos proyectos, y si se puede guardar en el repositorio.
- Cómo se comprueba la aceptación sin que la pantalla parpadee al arrancar.
- Cómo se anulan los códigos: quitar a alguien y salir son hoy escrituras del cliente, que no puede tocar `invites`.

## Qué habrá que actualizar

- **`web/`, en los tres idiomas**: la página nueva de las normas; la **política de privacidad** (qué se guarda, que
  el equipo de AparK lee lo que se denuncia, con qué base legal y cuánto dura) y la de **eliminar la cuenta** (qué se conserva).
  La política promete avisar de los cambios importantes: por eso la pantalla de las normas pide también haberla
  leído, sin pedir que se acepte, porque son cosas distintas.
- **[`docs/GOOGLE-PLAY.md`](../../GOOGLE-PLAY.md)**: el inventario; *Seguridad de los datos*, donde el contenido de los
  usuarios suma el fin de seguridad; las instrucciones de acceso; y «Atender una denuncia», junto a la petición de
  borrado.
- **La clasificación del contenido**: volver a contestar el cuestionario cuando la versión esté en la prueba, no
  antes. Denuncia y moderación pasan de «no» a «sí»; bloqueo, no. Apuntar también las respuestas de ahora, que en la
  guía no están.
- **La cuenta de demostración**: necesita otro miembro, para que «Denunciar» se vea. Y una vez aceptadas las normas,
  quien venga después no las verá: hay que dejarla como estaba antes de cada envío.
- Como siempre, `AGENTS.md`, `DATA-MODEL.md`, `NAVIGATION.md`, `FIREBASE.md`, `ROADMAP.md` y el `CHANGELOG.md`.

## Riesgos

- **Que Google pida un botón de bloquear, o denunciar en cada texto.** Su regla general nombra lo primero, y pide
  denunciar «contenido y usuarios». Que aquí baste con denunciar a la persona, también por lo que escribe, es
  interpretación nuestra. Costaría un rechazo y una versión más; las dos cosas se pueden añadir después.
- **El reglamento europeo de servicios digitales** ([2022/2065][dsa], arts. 14, 16 y 17) pide a quien aloja contenido
  de otros confirmar que ha recibido una denuncia, contar la decisión y explicar los motivos a la persona
  afectada, y solo exime a las empresas pequeñas de la parte de las plataformas públicas. No sé si alcanza a una
  app gratuita y no comercial. El criterio 14 ya incluye esos pasos, porque cuestan un correo cada uno, pero no es
  un análisis legal.
- **Las normas las redactamos nosotros**, sin abogado. Se escriben cortas y claras, no como un contrato.

## Fuera de alcance

- **El filtro previo que pide Apple.** Google no lo pide. Se decide en la spec de la App Store: o una lista de
  palabras en tres idiomas (tamaño M, con falsos positivos), o defender en la revisión que no hay nada público.
- **Si Apple acepta que no haya «Bloquear».** Su regla 1.2 lo pide expresamente, y se decide en esa misma spec.
- Apelar una decisión desde la app: se responde al correo.
- Comprobar la edad. Las normas dicen 18 años, como la ficha y la política.

[ugc]: https://support.google.com/googleplay/android-developer/answer/9876937?hl=es
[ugc-help]: https://support.google.com/googleplay/android-developer/answer/12923286?hl=es
[apple]: https://developer.apple.com/app-store/review/guidelines/#user-generated-content
[dsa]: https://eur-lex.europa.eu/legal-content/ES/TXT/HTML/?uri=CELEX:32022R2065
[alertas]: https://docs.cloud.google.com/logging/docs/alerting/log-based-alerts
[limites]: https://docs.cloud.google.com/logging/docs/alerting/monitoring-logs
[precio]: https://cloud.google.com/products/observability/pricing
[extensiones]: https://firebase.google.com/docs/extensions/faq-and-troubleshooting
