# Spec: El fin del aparcamiento regulado, a todos los miembros

- **ID**: 035-regulated-push
- **Estado**: Implementada y en producción; falta probar allí un aviso entre dos móviles — diseño en [design.md](design.md), tareas en [tasks.md](tasks.md)
- **Fecha**: 2026-12-26

## Problema / Por qué

Cuando se pone la hora de fin del aparcamiento regulado ([spec 030](../030-regulated-parking/spec.md)),
solo avisa el móvil de quien la puso. Si esa persona no ve el aviso, lo olvida o está sin batería, nadie
más se entera hasta que llega la multa.

La spec 030 lo dejó fuera porque hacían falta notificaciones push. La
[spec 033](../033-push-notifications/spec.md) ya las tiene. Lo pidió Alberto probando la 2.1.0 en
producción: si a uno se le pasa, otro miembro puede preguntarle.

## Objetivos

- Que los **demás miembros** reciban una notificación **5 minutos antes** de la hora de fin.
- Que el aviso diga **quién lo aparcó**, para saber a quién preguntar.
- Que se pueda apagar como los otros avisos: por tipo, en *Cuenta*, y por vehículo, con la campana.

## No-objetivos

- **Cambiar el aviso local.** Quien puso la hora sigue recibiendo solo el de su móvil, con la antelación
  y la alarma que eligió.
- **Elegir la antelación** del aviso a los demás. Son siempre 5 minutos.
- **Avisar otra vez** cuando la hora ya ha pasado.
- **Contestar o ampliar el tiempo** desde la notificación.
- **Sonar como una alarma** en los móviles de los demás.

## Historias de usuario

- Como **miembro de un coche compartido**, quiero enterarme de que se acaba la zona azul, para
  preguntarle a quien lo aparcó o ir yo a moverlo.
- Como **quien puso la hora**, quiero que los demás también lo sepan, por si no veo el aviso.
- Como **persona a la que no le interesa**, quiero apagar este aviso sin perder los demás.

## Criterios de aceptación

### Recibirlo

1. **Dado** un vehículo con miembros A, B y C, y A pone la hora de fin a las 10:00, **cuando** son las
   9:55, **entonces** B y C reciben una notificación con el nombre del vehículo, que quedan 5 minutos y
   quién lo aparcó. A no la recibe: tiene la de su propio móvil.
2. **Dado** que A aparcó y **B** puso la hora, **cuando** quedan 5 minutos, **entonces** la reciben A y C,
   y no B. A lee el aviso sin «lo aparcó A».
3. **Dado** una hora puesta, **cuando** alguien vuelve a aparcar, la quita o borra el vehículo antes del
   aviso, **entonces** no llega nada.
4. **Dado** una hora que se cambia de las 10:00 a las 11:00, **cuando** son las 9:55, **entonces** no
   llega nada; llega a las 10:55, una sola vez.
5. **Dado** una hora puesta cuando quedan 5 minutos o menos, **entonces** los demás no reciben aviso.
6. **Dado** un móvil apagado o sin conexión a la hora del aviso, **cuando** vuelve después de la hora de
   fin, **entonces** el aviso no aparece con retraso: ya no sería verdad.
7. **Dado** alguien que deja de ser miembro antes del aviso, **entonces** no lo recibe. Quien se une
   antes, sí.
8. **Dado** el móvil en español, inglés o francés, **entonces** el aviso está en ese idioma, y no dice
   dónde está el vehículo.
9. **Dado** el aviso, **cuando** se toca, **entonces** la app abre el mapa en ese vehículo.

### Elegirlo

10. **Dado** *Cuenta* → «Notificaciones», **entonces** hay un quinto interruptor, «Zona regulada»,
    encendido de serie. **Cuando** se apaga, el aviso deja de llegar a todos los móviles de esa cuenta;
    los otros cuatro no cambian, y el aviso local tampoco.
11. **Dado** un vehículo silenciado con la campana, **entonces** este aviso tampoco llega.

### Convivencia

12. **Dado** un móvil que sigue en la 2.1.0, **cuando** otro pone la hora, **entonces** recibe el aviso
    igual, aunque no tenga el interruptor.
13. **Dado** que la hora la pone un móvil con la 2.1.0, **entonces** los demás reciben el aviso. Quien la
    puso puede recibirlo también, porque esa versión no dice quién es: se acepta mientras actualizan.
14. **Dado** el aviso local de la spec 030, **entonces** funciona como antes.

## Preguntas abiertas

- ~~¿Cuánto antes?~~ **5 minutos** (Alberto, 2026-12-26).
- ~~¿Quien puso la hora recibe también el push?~~ **No**: le basta con el de su móvil (Alberto,
  2026-12-26).
- **¿Cómo se programa** a una hora exacta desde el servidor, y qué pasa si la hora cambia?
- **¿Cómo sabe el servidor quién puso la hora?** Hoy solo se guarda quién aparcó.

## Fuera de alcance

- Distinguir las tarjetas de los vehículos en el mapa: es la spec siguiente.
- Guardar un historial de aparcamientos regulados.
