# Spec: Notificaciones — lo que pasa en tus vehículos, aunque no abras la app

- **ID**: 033-push-notifications
- **Estado**: Implementada, salvo los avisos en la release, que esperan al despliegue en producción — diseño en [design.md](design.md), tareas en [tasks.md](tasks.md)
- **Fecha**: 2026-12-20

## Problema / Por qué

AparK sabe muchas cosas que interesan a todos los miembros de un vehículo, pero solo las cuenta a quien
abre la app:

- **Dónde está el coche.** Si Edu lo aparca, los demás se enteran solo si miran el mapa. Quien va a
  cogerlo al día siguiente no sabe que alguien lo movió.
- **Las incidencias** ([spec 019](../019-incidents/spec.md)). Una rueda baja reportada por la noche no
  llega a quien saca el coche por la mañana, que es justo quien debe saberlo. Tampoco se entera nadie
  de que ya está arreglada.
- **Los vencimientos** ([spec 025](../025-due-dates/spec.md)). La ITV, el seguro o el impuesto avisan
  en «Pendiente» y en el número de *Vehículos* desde 30 días antes, pero solo dentro de la app. Si
  nadie la abre esa semana, la ITV vence igual.

Es la fase 4 del [`ROADMAP.md`](../../ROADMAP.md), y va después de la fase 3 por una razón: ahora sí
hay algo de lo que avisar. La [spec 032](../032-apple-developer/spec.md) dejó lista la clave de APNs en
los dos proyectos de Firebase, que es lo que el iPhone necesitaba.

Hoy la app ya manda una notificación: el aviso local de que se acaba el tiempo del aparcamiento
regulado ([spec 030](../030-regulated-parking/spec.md)). Lo programa el propio móvil, sin servidor, y
solo avisa a quien lo puso. Esta spec es lo contrario: un aviso que **sale del servidor** y llega a
**los demás**.

## Objetivos

- Que cada miembro de un vehículo reciba una notificación cuando:
  1. **otro miembro lo aparca**;
  2. **se abre una incidencia**;
  3. **se resuelve una incidencia**;
  4. **a un vencimiento le queda una semana**;
  5. **a un vencimiento le queda un día**;
  6. **un vencimiento ha vencido**.
- Que cada persona elija en *Cuenta* **qué tipos de aviso quiere**, y que pueda **silenciar un
  vehículo** concreto sin salir de él ni afectar a los demás miembros.
- Que tocar una notificación lleve a donde está lo que cuenta.
- Funcionar igual en Android y en iPhone, con la app cerrada.
- Subir a la **2.1.0**.

## No-objetivos

- **Avisar a quien hizo la acción.** Quien aparca, reporta o resuelve ya lo sabe.
- **Vencimientos por kilómetros.** La revisión puede tener `dueKm`, pero la app no sabe los kilómetros
  del coche. Solo avisa la fecha.
- **Cambiar el aviso del aparcamiento regulado.** Sigue siendo local y solo para quien lo puso.
- **Un plazo de aviso que elija cada uno.** Son siempre una semana, un día y el día después de
  vencer.
- **Notificaciones agrupadas o resúmenes diarios.** Cada aviso es una notificación.
- **Avisos de cuenta o de miembros**: que te inviten, que te quiten de un vehículo, que cambie el
  dueño, el historial de mantenimiento. Se pueden añadir después sobre la misma base.
- **Una bandeja de notificaciones dentro de la app.**

## Historias de usuario

- Como **miembro de un coche compartido**, quiero saber cuándo otro lo ha aparcado, para no buscarlo
  donde lo dejé yo.
- Como **quien va a coger el coche mañana**, quiero enterarme de la incidencia que reportaron anoche,
  antes de subirme.
- Como **quien reportó una incidencia**, quiero saber cuándo otro la marca como resuelta.
- Como **miembro**, quiero que la app me recuerde la ITV una semana antes y el día anterior, y que me
  diga si se ha pasado, aunque no la abra.
- Como **persona que comparte un coche que casi no usa**, quiero silenciar ese vehículo sin dejar de
  ser miembro y sin quitarles los avisos a los demás.
- Como **persona a la que no le interesa saber dónde aparcan los demás**, quiero apagar ese tipo de
  aviso y seguir recibiendo las incidencias y los vencimientos.

## Criterios de aceptación

### Recibir avisos

1. **Dado** un vehículo con dos miembros, A y B, **cuando** A lo aparca, **entonces** B recibe una
   notificación que dice quién lo ha aparcado y qué vehículo, y si es en su plaza habitual. A no
   recibe nada.
2. **Dado** ese vehículo, **cuando** A abre una incidencia, **entonces** B recibe una notificación con
   el vehículo y la incidencia: su tipo traducido, o el nombre que se le dio. A no recibe nada.
3. **Dado** una incidencia abierta, **cuando** A la marca como resuelta, **entonces** B recibe una
   notificación de que está resuelta y quién lo ha hecho. Si A pulsa «Deshacer» enseguida, B puede
   haberla recibido ya: no se intenta retirarla.
4. **Dado** un vencimiento con fecha, **cuando** faltan 7 días, **entonces** todos los miembros
   reciben una notificación que dice qué vence, de qué vehículo y cuándo. Llega una vez, a las 9 de la
   mañana, hora peninsular española.
5. **Dado** ese vencimiento, **cuando** falta 1 día, **entonces** reciben otra notificación igual, que
   dice «mañana».
6. **Dado** ese vencimiento, **cuando** pasa su fecha sin que nadie lo marque como hecho,
   **entonces** reciben una notificación de que ha vencido. Llega una vez, a las 9 del día
   siguiente a la fecha, no todos los días.
7. **Dado** un vencimiento que se marca como hecho o cuya fecha se cambia, **cuando** llega el día en
   que tocaba un aviso de la fecha vieja, **entonces** no llega: los avisos siguen a la fecha actual.
   Si la fecha nueva vuelve a estar a 7 días o a 1, sus avisos llegan.
8. **Dado** un vencimiento creado o cambiado a menos de 7 días, **cuando** pasa ese umbral,
   **entonces** no llega el aviso de la semana con retraso. Llega el del día anterior, si toca.
9. **Dado** que una persona deja de ser miembro, o borra su cuenta, **cuando** pasa algo en el
   vehículo, **entonces** no recibe nada.
10. **Dado** una persona con la sesión abierta en dos móviles, **cuando** pasa algo, **entonces** le
    llega a los dos. **Dado** que cierra la sesión en uno, **entonces** ese deja de recibir avisos de
    esa cuenta.
11. **Dado** el idioma del móvil en español, inglés o francés, **cuando** llega una notificación,
    **entonces** está en ese idioma, como el resto de la app.

### Tocar una notificación

12. **Dado** la notificación de que han aparcado, **cuando** la toco, **entonces** la app abre el mapa
    con ese vehículo seleccionado.
13. **Dado** la de una incidencia o un vencimiento, **cuando** la toco, **entonces** la app abre el
    detalle de ese vehículo. Si ya no soy miembro, me lo dice en vez de fallar.
14. **Dado** que la app estaba cerrada o sin sesión, **cuando** toco una notificación, **entonces**
    arranca con normalidad; si no hay sesión, va a entrar y no a una pantalla rota.

### Elegir qué avisos

15. **Dado** *Cuenta*, **cuando** la miro, **entonces** hay una sección «Notificaciones» con un
    interruptor por tipo de aviso: aparcar, incidencia abierta, incidencia resuelta y vencimientos.
    El de vencimientos enciende o apaga a la vez sus tres avisos: una semana antes, el día anterior y
    vencido. Todos empiezan encendidos.
16. **Dado** un tipo apagado, **cuando** pasa algo de ese tipo, **entonces** no me llega en ninguno de
    mis móviles. La elección es de la cuenta, no del móvil: se ve igual en todos.
17. **Dado** el detalle de un vehículo, **cuando** cualquier miembro elige «Silenciar notificaciones»,
    **entonces** deja de recibir **todos** los avisos de ese vehículo, en todos sus móviles. Los demás
    miembros siguen recibiéndolos. Se puede volver a activar desde el mismo sitio, y el detalle
    muestra que está silenciado.
18. **Dado** que el sistema no deja a la app mandar notificaciones, **cuando** miro la sección de
    *Cuenta*, **entonces** lo dice y ofrece ir a los ajustes del sistema, en lugar de mostrar
    interruptores que no hacen nada.

### El permiso

19. **Dado** alguien que acaba de entrar, **cuando** llega a la app, **entonces** el permiso de
    notificaciones se pide en un momento que se entiende, con una frase que dice para qué. No en la
    pantalla de bienvenida antes de entrar.
20. **Dado** que dice que no, **cuando** sigue usando la app, **entonces** todo funciona igual, sin
    avisos, y no se le vuelve a preguntar en cada arranque.
21. **Dado** el aviso local del aparcamiento regulado (spec 030), **cuando** se usa después de esta
    spec, **entonces** funciona como antes.

### Fiabilidad y privacidad

22. **Dado** un móvil que lleva tiempo sin abrir la app, o que se ha reinstalado, **cuando** pasa
    algo, **entonces** los avisos le llegan si el sistema le dio permiso. Un móvil que ya no existe deja
    de recibirlos solo, sin acumularse para siempre.
23. **Dado** que una notificación se ve en la pantalla de bloqueo, **cuando** alguien la lee,
    **entonces** no dice la ubicación ni la nota de una incidencia: solo quién, qué y qué vehículo.
24. **Dado** los emuladores de Firebase, **cuando** se prueba, **entonces** hay una forma documentada
    de comprobar a quién se mandaría cada aviso sin un móvil real, y las reglas nuevas tienen sus
    tests.

## Quién hace cada cosa

| Paso | Quién |
|------|-------|
| Activar *Push Notifications* en el App ID de release, en el portal de Apple | Alberto, con instrucciones |
| Código de la app, funciones, reglas, tests y documentación | Yo |
| Desplegar funciones y reglas en `apark-dev` | Yo |
| Probar con dos personas y dos móviles: Android e iPhone, debug y la IPA | Alberto |
| Desplegar en producción | Yo, cuando Alberto lo pida, con `-P prod` |

## Preguntas abiertas

- ~~¿Los avisos de vencimientos son tres interruptores, o uno?~~ **Uno** (Alberto, 2026-12-20): cuatro
  interruptores en total.
- ~~¿A qué hora llegan los avisos de vencimientos?~~ **A las 9, hora peninsular española** (Alberto,
  2026-12-20). Quien viva en otra zona horaria los recibe a la hora equivalente; quienes usan la app
  hoy están en España.
- ~~¿El aviso de «vencido» llega el día de la fecha o el siguiente?~~ **El siguiente**: una fecha es un
  día, y vence al acabar ese día.
- **¿Cómo se traduce el texto?** Lo manda el servidor, que no sabe el idioma del móvil. O la app le
  dice su idioma, o la notificación lleva claves que el móvil traduce con sus propios textos.
- **¿Cuándo se pide el permiso?** Al entrar por primera vez en *Inicio*, al crear o unirse a un
  vehículo, o al tocar la sección de *Cuenta*. Android 13 y iOS lo piden una sola vez de verdad.
- **¿Dónde viven los tokens y las preferencias?** En `users/{uid}` o en una subcolección, y qué pueden
  escribir las reglas. El silencio por vehículo es de cada persona, así que no puede ir en el
  documento del vehículo tal cual.
- **¿Qué pasa con el aviso de aparcar si alguien aparca varias veces seguidas?** Recolocar el pin unos
  metros, o «Deshacer», no deberían mandar tres notificaciones.
- **¿Una spec o dos?** Esta reúne los seis avisos. Los vencimientos piden otra pieza: una función que
  se ejecuta cada día y mira todos los vehículos. Si el diseño crece mucho, pueden ir en una spec
  aparte, la 034, sobre la base de esta.

## Fuera de alcance

- Avisos de miembros e invitaciones, de mantenimiento y de cambios en los datos del vehículo.
- Avisar por kilómetros.
- Elegir con cuánta antelación avisa cada vencimiento.
- La bandeja de notificaciones dentro de la app.
- Avisos en el reloj, CarPlay, Android Auto o widgets (fase 5).
- La exigencia de App Check, que sigue su calendario de la spec 032.
