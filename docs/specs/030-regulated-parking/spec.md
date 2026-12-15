# Spec: El aparcamiento regulado

- **ID**: 030-regulated-parking
- **Estado**: Implementada — diseño en [design.md](design.md)
- **Fecha**: 2026-12-14

## Problema / Por qué

Mucha gente aparca en **zona regulada**: zona azul, zona verde, parquímetros. Se paga por un tiempo, o
se aparca fuera del horario de pago y hay que **mover el coche antes de que empiece**, por ejemplo a
las 9:00 del día siguiente. Si se olvida, llega la multa.

A Alberto le pasa a menudo: aparca de noche fuera de horario y tiene que acordarse por la mañana. Hoy
la app guarda dónde está el coche, pero no hasta cuándo puede estar ahí.

Este es el caso en el que **un aviso del propio móvil sí sirve**. Quien aparca es quien tiene que
acordarse, la hora la pone esa persona, y el aviso tiene que llegar aunque no tenga conexión. No hace
falta servidor ni la cuenta de pago de Apple: funciona hoy en las dos plataformas.

## Objetivos

- Que, después de aparcar, se pueda poner **la hora a la que termina** el aparcamiento.
- Que el móvil de quien la pone **avise unos minutos antes**, con la app cerrada y sin conexión.
- Que, si se puede hacer bien, el aviso pueda **sonar como una alarma**, aunque el móvil esté en
  silencio.
- Que **todos los miembros vean** hasta cuándo puede estar el vehículo ahí, en la tarjeta y en el
  detalle.
- **No frenar el aparcar de un toque**: lo regulado se añade después, solo si hace falta.

## No-objetivos

- **Avisar a los demás miembros.** Eso son notificaciones push, que necesitan servidor y, en iPhone, la
  cuenta de pago. Aquí cada uno ve la hora en la app; el aviso le llega solo a quien la puso.
- **Pagar el aparcamiento** o conectar con apps de parquímetros. La app no sabe qué zona es ni cuánto
  cuesta.
- **Saber los horarios de cada ciudad.** La hora la pone quien aparca.
- **Varias horas** o un historial de aparcamientos. Hay una hora de fin por aparcamiento, como mucho.

## Historias de usuario

- Como persona que aparca de noche en zona azul, quiero que el móvil me avise a las 8:50 para mover el
  coche antes de las 9:00.
- Como persona que ha pagado una hora en el parquímetro, quiero que me avise antes de que se acabe, para
  volver o ampliar el tiempo.
- Como miembro de un vehículo compartido, quiero ver en la tarjeta que el coche está en zona regulada
  hasta las 10:00, para no llevarme una sorpresa si soy yo quien lo coge.

## Criterios de aceptación

1. **Dado** un vehículo aparcado, **cuando** se mira su tarjeta en el mapa, **entonces** hay una forma
   de poner la hora de fin, por ejemplo «Poner hora». También desde «Dónde está», en el detalle.
   **Y** aparcar sigue siendo un solo toque: nada pregunta por la hora al aparcar.
2. **Dado** que se elige poner la hora, **cuando** se abre el selector, **entonces** se puede:
   - elegir **una hora**: si esa hora ya ha pasado hoy, se entiende que es mañana, y se dice
     claramente («mañana a las 9:00»);
   - o usar **atajos de duración**: +30 min, +1 h y +2 h desde ahora.
3. **Dado** el selector, **cuando** se elige cuándo avisar, **entonces** se puede elegir 5, 10, 15 o
   30 minutos antes, con **10** por defecto.
4. **Dado** que se guarda una hora de fin, **cuando** llega el momento del aviso, **entonces** el móvil
   de quien la puso muestra una notificación, aunque la app esté cerrada y el móvil sin conexión.
   **Por ejemplo:** «El Coche compartido: la zona regulada termina a las 9:00», con el nombre del
   vehículo. **Y** tocarla abre la app en ese vehículo.
5. **Dado** el selector, **cuando** se marca «Como alarma», **entonces** el aviso suena como una alarma
   aunque el móvil esté en silencio, en la plataforma donde el diseño confirme que se puede hacer bien.
   Donde no se pueda, la casilla no aparece.
6. **Dado** un vehículo con hora de fin, **cuando** cualquier miembro mira el mapa, la tarjeta o el
   detalle, **entonces** ve «Hasta las 9:00», o «Hasta mañana a las 9:00». **Y** cuando la hora ya ha
   pasado, se nota: «Terminó a las 9:00», en el color de aviso.
7. **Dado** un vehículo con hora de fin, **cuando** alguien lo vuelve a aparcar, sea quien sea y como
   sea, **entonces** la hora de fin desaparece. **Y** el aviso pendiente se cancela en cuanto el móvil
   que lo programó se entera.
8. **Dado** un vehículo con hora de fin, **cuando** se cambia o se quita, **entonces** el aviso se
   reprograma o se cancela.
9. **Dado** que es la primera vez, **cuando** se guarda una hora, **entonces** la app pide permiso para
   las notificaciones. **Y** si se niega, la hora se guarda igual, se ve en la tarjeta, y la app dice
   que no podrá avisar y cómo activarlo en los ajustes.
10. **Dado** un formulario, **cuando** se usa en español, inglés o francés, con el tema claro o el
    oscuro, **entonces** todo está traducido y se ve bien.

## Preguntas abiertas

- **Dónde se guarda la hora.** Si va dentro de `lastLocation`, volver a aparcar la borra sola
  (criterio 7). Pero hoy las reglas solo dejan reescribir `lastLocation` a quien firma el aparcamiento
  con su email. ¿Puede cualquier miembro poner la hora, o solo quien aparcó? ¿Hace falta una rama de
  reglas propia, como la de la ubicación predeterminada?
- **Programar el aviso sin servidor**:
  - en Android, las alarmas exactas tienen restricciones desde Android 12 y 14
    (`SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`) y una política de Google Play sobre quién puede
    pedirlas;
  - en iOS, `UNUserNotificationCenter` con un disparador de fecha.
  ¿Qué precisión se consigue en cada una sin permisos especiales?
- **La alarma**:
  - en iOS, AlarmKit (iOS 26): ¿qué requisitos tiene y funciona sin la cuenta de pago?
  - en Android, ¿una alarma propia con pantalla completa, o crearla en la app de Reloj
    (`AlarmClock.ACTION_SET_ALARM`)? En el segundo caso, la app no podría cancelarla al volver a
    aparcar.
- **Cancelar al volver a aparcar** (criterio 7). El aviso lo programó un móvil, y lo cancela ese mismo
  móvil cuando se entera, que puede ser tarde si no abre la app. ¿Basta con que lo compruebe al abrirse
  y en segundo plano cuando pueda? ¿O se acepta que, en el peor caso, avise de un aparcamiento que ya no
  existe, y el aviso lo diga con su hora?
- **Las versiones anteriores**: una 1.4 que aparca reescribe `lastLocation` entero y borra la hora.
  Eso es justo lo que pide el criterio 7. ¿Hay algún otro caso en que una versión vieja la rompa?

## Fuera de alcance

- Avisar a los demás miembros (las push de la fase 4).
- Repetir el aviso, posponerlo o ampliar el tiempo desde la notificación.
- Saber si una calle es zona regulada o sus horarios.
- El widget (fase 5), aunque cuando exista tendrá que mostrar la hora de fin.
