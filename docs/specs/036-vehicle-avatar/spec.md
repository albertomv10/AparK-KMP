# Spec: Un avatar para cada vehículo, y abrir en el último que aparcaste

- **ID**: 036-vehicle-avatar
- **Estado**: Implementada, y sin llegar a producción — diseño en [design.md](design.md), tareas en [tasks.md](tasks.md)
- **Fecha**: 2026-12-28

## Problema / Por qué

Con más de un vehículo es fácil aparcar el que no es. Lo contó una persona de
la familia que usa la app, y mirando *Inicio* se ve por qué:

- **Las tarjetas son idénticas** salvo por el nombre: mismo tamaño, mismos botones, mismos colores.
- **El botón dice «Aparcar aquí»**, sin decir cuál.
- **La app se abre siempre en el primer vehículo de la lista**, con ese botón listo para pulsar. Los demás
  quedan a la derecha, fuera de la vista. Quien conduce el segundo tiene que acordarse de deslizar cada
  vez, y si no lo hace, mueve el coche de otra persona.

El vehículo ya guarda su color y su tipo, pero en el mapa no se usan para distinguirlo.

Se probaron varias ideas y Alberto eligió: un avatar 3D como los de Uber o Bolt, a la derecha del nombre,
teñido con el color del vehículo.

## Objetivos

- Que cada tarjeta se reconozca **de un vistazo**, sin leer: por la forma y el color del vehículo.
- Que el mismo avatar esté en **la lista de vehículos y en el detalle**, para que sea siempre el mismo coche.
- Que se pueda **elegir el avatar** al crear o editar el vehículo, y que lo vean todos los miembros.
- Que el botón diga **qué vehículo** se va a aparcar.
- Que la app se abra en **el último vehículo que aparcaste tú**, que casi siempre es el que buscas.

## No-objetivos

- **Una foto propia del vehículo.** Será otra spec, y entrará en el mismo selector como una opción más.
  Necesita Firebase Storage, que el proyecto todavía no usa.
- **Reproducir marcas y modelos.** Los avatares son genéricos: un SUV, no un Tiguan.
- **El avatar en el pin del mapa** o en el botón redondo que vuelve al vehículo: siguen con el icono de su
  tipo, que es lo que se lee a ese tamaño.
- **Ver todos los vehículos a la vez en el mapa** o corregir con «No, era el otro». Se vieron en el
  prototipo; si con esto sigue habiendo errores, serán lo siguiente.
- **Cambiar el orden de la lista.** Sigue siendo el que cada uno pone en *Vehículos*.

## Historias de usuario

- Como **persona con dos coches en casa**, quiero reconocer el mío sin leer, para no aparcar el otro.
- Como **quien conduce siempre el mismo coche**, quiero que la app se abra en él, aunque no sea el
  primero de la lista.
- Como **dueño de un vehículo**, quiero elegir el avatar que más se le parece.
- Como **miembro**, quiero ver el mismo avatar que los demás, para que hablemos del mismo coche.

## Criterios de aceptación

### El avatar en la tarjeta

1. **Dado** un vehículo, **entonces** su tarjeta del mapa enseña su avatar a la derecha del nombre, con la
   carrocería de su color. Los cristales, las ruedas y las luces no cambian.
2. **Dado** un vehículo sin color, **entonces** el avatar sale en gris.
3. **Dado** cualquiera de los 12 colores, en modo claro y en oscuro, **entonces** el avatar se distingue del
   fondo; también uno blanco en claro y uno negro en oscuro.
4. **Dado** un nombre largo o la letra grande del sistema, **entonces** todas las tarjetas siguen midiendo
   lo mismo y el avatar no tapa ni el nombre ni los botones. Si no caben, el que cede es el avatar.
5. **Dado** que se acaba de aparcar, **entonces** la tarjeta «Aparcado aquí» enseña el avatar del vehículo
   que se ha aparcado, para darse cuenta del error a tiempo de «Deshacer».
6. **Dado** el móvil sin conexión, **entonces** los avatares se ven igual.
7. **Dado** un lector de pantalla, **entonces** el avatar no se anuncia, porque el nombre está al lado. Al
   quitar «1 de 3» de la vista para hacerle sitio, la posición **se sigue anunciando**; en pantalla la dan
   los puntos de debajo.

### En «Tus vehículos» y en el detalle

8. **Dado** la lista de vehículos, **entonces** cada fila enseña el avatar del vehículo, con su color, donde
   antes estaba el icono de su tipo; también mientras se ordena.
9. **Dado** el detalle, **entonces** el avatar está a la derecha del nombre y la matrícula, a su altura y sin
   ser grande: acompaña al nombre, no lo sustituye.
10. **Dado** un nombre largo, sin matrícula o con la letra grande, **entonces** el nombre se lee entero en el
    detalle, y en la lista se corta como ahora.

### Elegirlo

11. **Dado** el formulario de crear o editar, **entonces** se puede elegir entre **siete** avatares:
   utilitario, berlina, familiar, SUV, furgoneta, autocaravana y moto. Salen teñidos con el color elegido, y
   si se cambia el color cambian al momento.
12. **Dado** un vehículo cuyo avatar nadie ha elegido, **entonces** sale el de su tipo: utilitario para un
   coche, y también si el tipo falta o es «Otro»; los demás, el suyo. Vale para todos los que ya existen,
   sin tocar nada, y al crear uno no obliga a elegir.
13. **Dado** un avatar elegido, **cuando** se cambia el tipo en el formulario, **entonces** vuelve a salir el
    del tipo nuevo, y se puede elegir otro. Corregir «Coche» por «Moto» no deja un SUV.
14. **Dado** el dueño, **cuando** guarda, **entonces** todos los miembros ven el avatar nuevo. Los demás
    miembros no pueden cambiarlo, como el resto de los datos del vehículo.
15. **Dado** un lector de pantalla en el formulario, **entonces** cada avatar dice su nombre y si está
    elegido.

### Los avatares

16. **Dado** el tamaño de la tarjeta, **entonces** los siete se distinguen entre sí por la forma, sin contar
    con el color; en particular los cuatro turismos.
17. **Dado** que son dibujos propios, **entonces** no copian los de otra app ni llevan el logo de ninguna
    marca, y el repositorio guarda con qué se generan.

### El botón

18. **Dado** un vehículo llamado «Tiguan», **entonces** el botón dice «Aparcar Tiguan» («Park Tiguan», «Garer
    Tiguan»). Si el nombre no cabe, se acorta con puntos suspensivos, siempre en una línea.

### Abrir en el último que aparcaste

19. **Dado** que lo último que aparqué con este móvil fue el Ibiza, **cuando** abro la app, **entonces** el
    mapa sale en el Ibiza, aunque sea el segundo de la lista y aunque **otro miembro lo haya aparcado
    después**.
20. **Dado** ese caso, **entonces** la app sale directamente ahí: no enseña primero otra tarjeta ni desliza.
21. **Dado** que aparco el Tiguan por error y pulso «Deshacer», **entonces** el último sigue siendo el que era
    antes. Solo mirar una tarjeta tampoco cuenta.
22. **Dado** un móvil donde todavía no he aparcado nada con esta versión, **entonces** sale el vehículo cuyo
    aparcamiento más reciente es mío. Si no hay ninguno, el primero de la lista, como hoy.
23. **Dado** que ya no soy miembro del último que aparqué, o se borró, **entonces** se aplica lo del
    criterio 22.
24. **Dado** que abro la app desde una notificación, **entonces** manda el vehículo del aviso.
25. **Dado** que la app sigue abierta de antes y vuelvo a ella **pasados 30 minutos o más**, **entonces**
    también sale en el último que aparqué. Antes de eso, y al cambiar de pestaña, se queda en la tarjeta que
    estaba viendo.
26. **Dado** que entra otra cuenta en el mismo móvil, **entonces** no hereda el último de la anterior.

### Convivencia

27. **Dado** un móvil con una versión anterior, **entonces** sigue funcionando: no enseña el avatar, y editar
    el vehículo desde él no borra el elegido.
28. **Dado** un avatar que esta versión no conoce, de una futura, **entonces** se enseña el del tipo, y editar
    otro dato no lo borra.

## Preguntas abiertas

- ~~¿Suelto a la derecha o en un hueco a la izquierda?~~ **Suelto a la derecha** (Alberto, 2026-12-28).
- ~~¿Silueta plana o 3D?~~ **3D**, teñido con el color del vehículo (Alberto, 2026-12-28).
- ~~¿Entra aquí abrir en el último vehículo aparcado?~~ **Sí** (Alberto, 2026-12-28).
- ~~¿Volver al último aparcado tras un rato fuera (criterio 25)?~~ **Sí, a los 30 minutos** (Alberto,
  2026-12-28). El móvil puede tener la app abierta durante días, y sin esto el problema volvería cada vez que
  alguien mira dónde está el otro coche y la cierra.
- ~~¿El avatar también en la lista y en el detalle?~~ **Sí**, en la lista en vez del icono, y en el detalle a la
  altura del nombre y la matrícula (Alberto, 2026-12-28).
- ~~¿Dónde va el selector en el formulario?~~ A la vista, después de la matriculación, con el color justo debajo,
  que sale de «Más datos» (plan aprobado, 2026-12-28).

## Fuera de alcance

- La foto propia del vehículo (ver No-objetivos).
- Más formas: descapotable, pickup, scooter, bicicleta. Se añaden modelando otra y sumando su código.
- Proponer el avatar a partir de la marca y el modelo.
