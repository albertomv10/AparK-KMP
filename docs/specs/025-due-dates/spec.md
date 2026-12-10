# Spec: Los vencimientos de un vehículo — ITV, revisión, seguro e impuesto

- **ID**: 025-due-dates
- **Estado**: Implementada — diseño en [design.md](design.md)
- **Fecha**: 2026-12-09

## Problema / Por qué

Un coche tiene fechas que no perdonan: la ITV, el seguro, el impuesto de circulación, la revisión del
taller. En un coche de una sola persona, esa persona se acuerda —o no—. En un coche compartido, cada
uno cree que se acuerda otro: la pegatina de la ITV está en el parabrisas, el recibo del seguro le
llega a uno solo, y nadie sabe cuándo tocaba la revisión. Pasar la ITV tarde es una multa, y circular
con ella caducada, también.

Hoy AparK no guarda ninguna fecha del vehículo. El [`ROADMAP.md`](../../ROADMAP.md) lo tiene como 3.2,
«ITV y revisiones», y [`DATA-MODEL.md`](../../DATA-MODEL.md) ya prevé dónde viven: una subcolección
`reminders` por vehículo. Es también lo que la fase 4 necesita para avisar con notificaciones, y por
eso va antes.

## Objetivos

- **Cada vehículo guarda sus vencimientos**: la ITV, la revisión, el seguro, el impuesto de
  circulación y los que cada uno quiera añadir con su nombre.
- **Que se vean antes de que pasen**: en «Pendiente», junto a las incidencias, cuando falta poco o ya
  han vencido.
- **Que no haya que hacer cuentas**: al marcar uno como hecho, la app propone el siguiente; y para la
  ITV, si se sabe cuándo se matriculó el vehículo, propone la fecha según las reglas de la DGT.

## No-objetivos

- **Notificaciones push.** Son la fase 4, y se apoyarán en lo que guarda esta spec. Aquí el aviso es
  dentro de la app.
- **Un historial de mantenimiento**: qué se hizo en cada revisión, con kilómetros, taller y coste. Es
  la 3.3 del roadmap. Aquí solo se recuerda cuándo fue la última vez.
- **Saber los kilómetros del coche.** La app no los conoce; los de una revisión son un dato que se
  escribe a mano, solo para leerlo.
- **Pedir cita en la ITV o renovar el seguro desde la app.**
- **Los datos del seguro** (compañía, teléfono de asistencia, póliza). `DATA-MODEL.md` los propone
  como atributo del vehículo; aquí el seguro solo tiene su fecha de renovación.

## Historias de usuario

- Como miembro de un coche compartido, quiero apuntar cuándo toca la ITV para que todos lo sepan, no
  solo quien la pasó.
- Como miembro, quiero ver en «Pendiente» que la ITV vence en dos semanas, sin tener que entrar en
  cada vehículo.
- Como quien acaba de pasar la ITV, quiero marcarla como hecha y que la app me proponga la siguiente
  fecha.
- Como miembro, quiero añadir un vencimiento que no está en la lista —«Tarjeta de la zona azul»— con
  su nombre.

## Criterios de aceptación

**Los vencimientos de un vehículo**

1. **Dado** el detalle de un vehículo, **cuando** lo miro, **entonces** hay una sección
   «Vencimientos» con los que tiene, ordenados por fecha, el más próximo primero. Cada uno dice qué es
   y cuándo vence, y si ya ha vencido o falta poco se distingue a la vista. Sin ninguno, la sección
   invita a añadir el primero.
2. **Dado** esa sección, **cuando** añado un vencimiento, **entonces** elijo el tipo —ITV, revisión,
   seguro, impuesto de circulación u otro— y su fecha. De cada tipo fijo hay como mucho uno por
   vehículo, y el formulario no ofrece los que ya existen. «Otro» lleva un nombre libre de 1 a 40
   caracteres, y puede haber varios.
3. **Dado** cualquier vencimiento, **cuando** lo añado o lo edito, **entonces** puedo dejar una nota
   opcional de hasta 280 caracteres («Taller de la calle Mayor»). La revisión admite además los
   kilómetros a los que toca, opcionales y solo para leerlos.
4. **Dado** un vencimiento, **cuando** lo edito o lo borro, **entonces** se guarda, con un
   «Deshacer» al borrar, como al resolver una incidencia.
5. **Dado** que soy miembro, sea o no el dueño, **cuando** añado, edito, marco como hecho o borro un
   vencimiento, **entonces** se guarda; y las reglas no dejan hacerlo a quien no es miembro ni guardar
   uno mal formado (sin fecha, con un tipo desconocido, con un nombre o una nota demasiado largos).

**Marcarlo como hecho**

6. **Dado** un vencimiento, **cuando** lo marco como hecho, **entonces** la app me pide la fecha del
   siguiente con una propuesta ya escrita, que puedo cambiar:
   - **ITV**: la que toca según las reglas de la DGT, si el vehículo tiene fecha de matriculación y su
     tipo tiene reglas (criterio 9); si no, un año después;
   - **revisión, seguro e impuesto**: un año después de la fecha que tenía;
   - **otro**: sin propuesta; la escribo yo, o lo marco como hecho sin siguiente y desaparece.

   Al guardar, el vencimiento pasa a la fecha nueva, y recuerda cuándo se hizo el anterior
   («Última: 3 mar 2026»).
7. **Dado** que quiero deshacerlo, **cuando** toco «Deshacer» justo después, **entonces** vuelve a
   la fecha de antes.

**La ITV y la fecha de matriculación**

8. **Dado** los datos del vehículo, **cuando** los edito, **entonces** puedo poner su fecha de
   primera matriculación (día, mes y año, como en el permiso de circulación), opcional. La edita
   quien edita los datos, el dueño.
9. **Dado** un turismo o una moto con fecha de matriculación, **cuando** añado su ITV por primera
   vez, **entonces** la fecha viene propuesta según las reglas de la DGT para su tipo y
   su antigüedad, y puedo cambiarla. La app dice que es una propuesta: manda lo que pone el informe de
   la ITV.

**Avisos en «Pendiente»**

10. **Dado** un vencimiento que ya ha vencido o que vence en 30 días o menos, **cuando** miro
    «Pendiente» en *Vehículos*, **entonces** aparece allí, con el vehículo y cuánto falta («Vence en
    12 días», «Venció hace 3 días»), y al tocarlo se abre el detalle del vehículo.
11. **Dado** esos vencimientos, **cuando** miro la chapita de *Vehículos*, **entonces** cuentan en
    ella junto a las incidencias abiertas.
12. **Dado** que alguien añade, cambia o marca como hecho un vencimiento, **cuando** lo veo en otro
    móvil, **entonces** la sección, «Pendiente» y la chapita cambian sin recargar. Y al pasar el
    tiempo, uno entra en «Pendiente» el día que le toca, sin que nadie lo toque.

**En todas partes**

13. **Dado** que no hay conexión, **cuando** añado, edito o marco como hecho un vencimiento,
    **entonces** se ve al momento y se sube cuando vuelve la conexión, como las incidencias.
14. **Dado** que se borra un vehículo, **cuando** se completa el borrado, **entonces** sus
    vencimientos se borran con él, como sus incidencias.
15. **Dado** una versión anterior de la app, **cuando** se usa con vehículos que tienen vencimientos,
    **entonces** nada se rompe: simplemente no los ve.
16. **Dado** Android y iOS, en español, inglés y francés, en claro y en oscuro, **cuando** uso todo lo
    anterior, **entonces** se cumple igual.

## Preguntas abiertas — resueltas con Alberto

1. **¿Qué vencimientos?** → **Todos**: ITV, revisión, seguro, impuesto de circulación y otros con
   nombre libre.
2. **¿Cómo se sabe la fecha de la ITV?** → **A mano, con una propuesta**: si se conoce la fecha de
   matriculación, la app propone la siguiente según las reglas de la DGT, y se puede corregir.
3. **¿Dónde avisa?** → **En «Pendiente»** y en la chapita, junto a las incidencias. Ni en la tarjeta
   del mapa ni con notificaciones (fase 4).
4. **¿Quién los cambia?** → **Cualquier miembro**, como las incidencias: quien lleva el coche a la ITV
   la apunta.

## Decisiones del diseño, con Alberto

5. **La fecha de matriculación se guarda completa**, no solo mes y año: la norma cuenta los plazos
   desde ese día exacto, y con mes y año la propuesta podía caer hasta un mes tarde. Cambia el
   criterio 8.
6. **Solo los turismos y las motos reciben propuesta de ITV.** Las furgonetas y las autocaravanas
   siguen los plazos de turismo o de mercancías según cómo estén homologadas en su ficha, que la app
   no conoce, y proponer mal es peor que no proponer. Cambia el criterio 9.

## Preguntas para el diseño — resueltas en [design.md](design.md)

- **Las reglas de la ITV**, que hay que comprobar contra la norma vigente (el Real Decreto 920/2017 y
  sus cambios) y no de memoria: los plazos de turismos, motos y ciclomotores, furgonetas y
  autocaravanas, y qué tipos de AparK no tienen reglas claras y no reciben propuesta. Van en una
  función pura, con tests.
- **Cómo se guarda una fecha sin hora**, para que «vence el 3 de marzo» no se convierta en el 2 en
  otro huso horario: un texto `AAAA-MM-DD`, o un `Timestamp` a mediodía UTC.
- **El índice.** El cliente lee los vencimientos de cada vehículo y no necesita ninguno; la función
  programada de la fase 4 buscará en todos (`collectionGroup`) por fecha. Si se crea ya, en
  `firestore.indexes.json`, o con la fase 4.
- **Cómo entran en «Pendiente»** sin otra escucha por pantalla: la spec 020 abre una por vehículo
  para las incidencias, compartida entre *Inicio*, *Vehículos* y la chapita. Los vencimientos son
  otra consulta por vehículo, y el «faltan 30 días» depende del día de hoy, que cambia sin que
  cambien los datos.
- **El orden en «Pendiente»** cuando se mezclan incidencias (la más reciente primero) y vencimientos
  (el más próximo primero): juntos o en dos grupos.
- **Dónde va la fecha de matriculación** en el formulario de datos del vehículo, y cómo la validan
  las reglas.

## Fuera de alcance

- **Notificaciones** (fase 4), aunque esta spec deja preparados los datos que leerá su función.
- **El historial de mantenimiento** (3.3) y **los datos del seguro**.
- **Avisos en la tarjeta del mapa.**
- **Un plazo de aviso distinto por vencimiento**: todos avisan 30 días antes.

## Después de probarla (2026-12-10)

Alberto lo probó en su móvil y funciona. Señaló algo que queda para otra spec: **al crear un vehículo
solo el nombre es obligatorio**, así que quien lo da de alta deprisa no elige el tipo, y sin tipo —ni
fecha de matriculación— no hay propuesta de ITV. Pedir el tipo al crear, o invitar a completarlo al
añadir la ITV, haría que la propuesta se usara más. Lo hace la
[spec 026](../026-vehicle-type-on-create/spec.md).
