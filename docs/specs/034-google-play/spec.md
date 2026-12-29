# Spec: AparK en Google Play

- **ID**: 034-google-play
- **Estado**: Programada en la 2.3.0; falta publicarla — diseño en [design.md](design.md), tareas en [tasks.md](tasks.md)
- **Fecha**: 2026-12-26, revisada el 2026-12-29

## Problema / Por qué

En Android, AparK solo llega a quien Alberto invita a App Distribution. El 24 de noviembre se decidió
que las tiendas esperaran a que la app estuviera más completa, y con Android primero. Desde entonces
han entrado las incidencias, los vencimientos, el historial, el rediseño y las notificaciones: las
fases 0 a 4 del [ROADMAP](../../ROADMAP.md) están hechas.

Hay un plazo que no se puede acortar. La cuenta de desarrollador es personal y posterior al 13 de
noviembre de 2023, así que Google exige una **prueba cerrada con al menos 12 testers apuntados durante
14 días seguidos** antes de poder pedir el acceso a producción ([ayuda de Play Console][testers]). Quien
se sale y vuelve empieza de cero. Después, la revisión suele tardar hasta siete días.

Y para abrir esa prueba faltan piezas:

- la **política de privacidad**, publicada en una URL y enlazada también desde la app
  ([datos de usuario][userdata]);
- una **página web para pedir que se borre la cuenta** sin tener la app instalada
  ([borrado de cuentas][deletion]);
- las declaraciones de Play Console: seguridad de los datos, clasificación, público objetivo, pantalla
  completa y acceso para quien revisa;
- la ficha: textos, icono, gráfico de cabecera y capturas.

Además, dos cosas que el ROADMAP dejó anotadas para «antes de publicar»:

- **la copia de seguridad de Android** (`allowBackup="true"`, sin exclusiones) puede restaurar en un
  móvil nuevo la sesión y la caché de Firestore del anterior. Desde la spec 033 es peor: también copia
  el identificador de la instalación, así que los dos móviles compartirían su documento en `devices` y
  uno de ellos dejaría de recibir avisos;
- **las licencias** de las librerías y de los datos de terceros no se ven en ningún sitio de la app.

Y una que no existía al escribir el borrador: desde el 2026-12-29, **Firestore en producción solo responde a
la app verificada por App Check**, y las funciones lo harán después. Si la versión de Google Play, o el móvil
de quien la revisa, no pasa la verificación, verá una app vacía, y eso es motivo de rechazo.

## Objetivos

- AparK 2.3.0 en la **prueba cerrada** de Google Play, con al menos 12 testers durante 14 días.
- Pedir el **acceso a producción** al cumplirse el plazo, y publicar cuando Google lo apruebe.
- Que quien instala desde Google Play tenga **todo lo que funciona hoy**: Google, el mapa, los avisos y
  App Check.
- Que la política de privacidad, el borrado y las licencias queden hechos una vez y sirvan después para
  la App Store.

## No-objetivos

- La App Store. Lo que sirva para las dos se hace pensando en ella, pero no se envía nada.
- Una web de AparK: solo las páginas que exige la tienda.
- Borrar la cuenta desde la web iniciando sesión. La página permite **pedirlo**, y se atiende a mano.
- Monetización, anuncios o analítica de uso.
- Subir a Google Play desde la CI.

## Historias de usuario

- Como persona que comparte un vehículo, quiero instalar AparK desde Google Play para no depender de
  una invitación ni de una APK.
- Como usuario, quiero saber qué datos guarda AparK, quién los ve y cuánto tiempo.
- Como usuario que ya desinstaló la app, quiero pedir que borren mi cuenta sin volver a instalarla.
- Como quien ya usa AparK por App Distribution, quiero pasar a la versión de Google Play sin perder mis
  datos.

## Criterios de aceptación

**La política de privacidad y el borrado**

1. **Dado** cualquier navegador, sin iniciar sesión, **cuando** se abre la URL de la política, **entonces**
   se lee en español, inglés o francés, y dice: quién es el responsable y cómo contactar; qué datos se
   guardan (email, nombre, ubicación del vehículo aparcado, datos del vehículo, identificadores del móvil
   para los avisos e informes de fallos); para qué; quién los ve, incluidos los demás miembros del
   vehículo; con qué proveedores; cuánto duran; y cómo se borran.
2. **Dada** la política, **cuando** se compara con lo que la app guarda de verdad (las colecciones de
   Firestore, Auth, Crashlytics, FCM, App Check y Google Maps), **entonces** no falta nada ni sobra nada.
3. **Dada** la página de borrado, **cuando** la abre alguien sin la app, **entonces** ve el nombre «AparK»,
   cómo pedir el borrado sin instalarla, qué se borra, qué se conserva y en cuánto tiempo se atiende.
4. **Dada** una petición de borrado que llega por esa página, **cuando** se atiende, **entonces** hay un
   procedimiento escrito y probado en `apark-dev` que deja los datos igual que borrar desde la app, y que
   comprueba antes que la petición es de la dueña de la cuenta.
5. **Dada** la app, **cuando** abro *Cuenta*, **entonces** puedo abrir la política de privacidad; **y** antes
   de crear una cuenta, también.

**La app**

6. **Dada** la app, **cuando** abro *Cuenta* → «Licencias», **entonces** veo las librerías y los datos de
   terceros que lleva esa versión, con su licencia, incluida json-car-list. Funciona sin conexión, en
   Android y en iOS.
7. **Dado** un Android con la sesión iniciada, **cuando** se restaura su copia de seguridad en otro móvil,
   **entonces** la app empieza sin sesión y con un identificador de instalación propio.
8. **Dada** la 2.2.0 instalada, **cuando** se actualiza a la 2.3.0, **entonces** se conservan la sesión, el
   tema y los avisos del regulado programados.

**La versión de Google Play**

9. **Dada** la app instalada **desde Google Play**, **cuando** se usa, **entonces** funcionan entrar con
   Google, el mapa, los avisos push y la alarma del regulado, y sus peticiones salen verificadas en App
   Check.
10. **Dado** alguien con la versión de App Distribution, **cuando** instala la de Google Play, **entonces** se
    actualiza encima, sin desinstalar y con la sesión iniciada, porque llevan la misma firma.

**Play Console**

11. **Dado** el formulario de seguridad de los datos, **cuando** se envía, **entonces** coincide con la
    política y con lo comprobado en el criterio 2.
12. **Dada** la persona que revisa la app, **cuando** entra con la cuenta de demostración, **entonces** ve un
    vehículo compartido, aparcado, con una incidencia y un vencimiento, sin datos de personas reales. Lo ve
    **con App Check exigido**: se comprueba antes, en la prueba interna, que lo que llega desde Google Play
    sale verificado, y hay decidido qué hacer si las revisiones no lo pasan.
13. **Dada** la ficha, **cuando** se abre en español, inglés o francés, **entonces** el texto y las capturas
    están en ese idioma y enseñan la app actual, sin datos reales.
14. **Dada** la prueba cerrada, **cuando** pasan 14 días, **entonces** Play Console cuenta al menos 12
    testers apuntados sin interrupción y deja pedir el acceso a producción.
15. **Dados** los 14 días de prueba, **cuando** se pide el acceso, **entonces** hay notas de qué probaron los
    testers, qué dijeron y qué se cambió: Google lo pregunta en el formulario.

## Decisiones (Alberto, 2026-12-29)

- **El dominio**: `aparkapp.es`, que compra él. `apark.com`, `.es` y `.app` son de otros.
- **El email de contacto**: `contacto@aparkapp.es`. Los correos de la cuenta salen de `no-reply@aparkapp.es`.
- **El responsable** en la política: Alberto Medina (Alberto Medina Apps), su nombre de desarrollador.
- **La versión**: 2.3.0 (11), en Android y en iOS.
- **La clave de firma**: la de release actual, subida a Google Play cifrada con su herramienta. Así la app de
  Play se instala encima de la de App Distribution, y no cambian las huellas de Firebase, Google Maps ni App
  Check. La sube él: nadie más ve la clave.
- **Las páginas**: en **Firebase Hosting**, con ese dominio, no en GitHub Pages como decía el borrador. La dirección no lleva el
  usuario ni el nombre del repositorio, así que no se rompe si se renombra, y sirve más adelante para enlaces
  de invitación que abran la app. Se despliegan a mano, como las reglas.
- **Los testers van directos a la prueba cerrada**, aunque el enlace llegue unos días después del 31 de
  diciembre. Pasar antes por la interna serían dos enlaces en dos momentos. La interna la usa solo Alberto.
- **El público**: a partir de **18 años**, que evita los requisitos para menores.
- **Los países**: solo **España**, y se amplía cuando se quiera. Los testers tienen que tener su cuenta de
  Google Play en España.

## Preguntas abiertas

1. **Los testers.** Hacen falta 12 con Android y cuenta de Google, y hoy hay 4 plazas ocupadas entre los
   grupos de App Distribution. Propuesta: buscar **15**, porque solo cuentan los que llevan 14 días seguidos.
   Es lo que más tarda y se puede empezar ya.
2. **La pantalla completa de la alarma.** La alarma no es la función principal de AparK, así que Google no
   concede ese permiso por defecto y la persona lo activa en los ajustes, como ya hace la app. Hay que
   declararlo. Y confirmar en Play Console si pide algo para el servicio `systemExempted`, que la ayuda
   no menciona ([servicios en primer plano][fgs]).
3. **App Check y las revisiones de Google.** Firebase avisa de que los emuladores no pasan la verificación, y no
   dice nada de los móviles con los que Google prueba y revisa las apps ([Play Integrity][integrity]). Se mira en
   la prueba interna. Si fallan, hay que elegir entre apagar la exigencia mientras dura la revisión o aceptar
   menos garantías del móvil.

## Fuera de alcance

- El widget de Android, que es la spec siguiente y puede avanzar durante los 14 días.
- Partir `composeApp` y subir Compose ([spec 028](../028-compose-upgrade/spec.md)).
- La foto de perfil y el selector de idioma.

[testers]: https://support.google.com/googleplay/android-developer/answer/14151465
[userdata]: https://support.google.com/googleplay/android-developer/answer/10144311
[deletion]: https://support.google.com/googleplay/android-developer/answer/13327111
[fgs]: https://support.google.com/googleplay/android-developer/answer/13392821
[integrity]: https://firebase.google.com/docs/app-check/android/play-integrity-provider
