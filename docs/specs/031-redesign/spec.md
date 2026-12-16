# Spec: El rediseño visual

- **ID**: 031-redesign
- **Estado**: Implementada — diseño en [design.md](design.md), tareas en [tasks.md](tasks.md)
- **Fecha**: 2026-12-15

## Problema / Por qué

AparK funciona, pero **parece una plantilla**: es Material 3 de serie, con la fuente del sistema, los
colores generados por la herramienta de Material y los componentes tal cual vienen. Nada la distingue
de cualquier otra app hecha igual, y Alberto la ve «hecha con IA». Para publicarla en las tiendas, eso
importa: la ficha, las capturas y los primeros segundos deciden si alguien la instala o la abre una
segunda vez.

Lo que hace única a AparK no es el mapa, que tiene cualquiera, sino **saber quién aparcó el coche
compartido**. El diseño actual lo dice con una línea de texto gris.

El rediseño ya está hecho, en tres fases de consultoría:

1. **Auditoría** de la app actual.
2. **Tres direcciones**, en Figma. Alberto eligió «Señal» —la línea de Uber o Bolt: mapa apagado,
   negro para actuar, el azul de la señal de aparcamiento para la marca— con dos cosas de «Llavero»:
   - el avatar de quien aparcó, en su color, dentro del pin;
   - radios más suaves.
3. **El sistema de diseño y todas las pantallas**, en el lienzo
   [AparK · Sistema de diseño](https://claude.ai/artifact/ArCAPHMnTC35uq6kszz3xB):
   - fundamentos, marca y componentes;
   - 27 pantallas, en claro y en oscuro.

   Sus tokens están en `project/tokens.css`.

Esta spec es la cuarta fase: **llevarlo a la app**, en Android e iOS a la vez.

## Objetivos

- Que la app **se vea como el lienzo**, en claro y en oscuro, en las dos plataformas.
- Que **quien aparcó se vea de un vistazo**: su inicial y su color en el pin, la tarjeta, el detalle y
  la lista, y que una persona tenga siempre el mismo color.
- Una **marca propia**: el logotipo AparK con la K de trazo redondeado y el filete de la señal, el
  icono de la app y el arranque.
- Que los fundamentos —colores, tipografía, radios, espaciado, sombras— y los componentes vivan en
  **un solo sitio**, de modo que una pantalla nueva salga con el diseño sin pensarlo.
- Cuatro **cambios de experiencia** que trae el diseño:
  1. **El momento de aparcar** es la propia tarjeta, que pasa a «Aparcado aquí» con «Deshacer» y «Hora
     de fin», en lugar de un aviso aparte.
  2. **El detalle** se abre con un resumen y se ordena en cuatro secciones: Estado, Historial, Datos y
     Miembros.
  3. **«Pendiente», en *Vehículos***, se agrupa por vehículo: cuántas cosas tiene y las tres más
     urgentes.
  4. **Una bienvenida** la primera vez: un carrusel de tres pasos que enseña qué es la app y cómo se
     usa, y después una entrada sencilla con «Crear cuenta» y «Ya tengo cuenta».

## No-objetivos

- **Funciones nuevas.** Todo lo que se puede hacer hoy se sigue pudiendo hacer, y nada más. Los cuatro
  cambios de arriba reordenan lo que ya existe.
- **Tocar los datos.** Ni Firestore, ni las reglas, ni las funciones cambian; una versión anterior de la
  app y esta conviven sin saberlo.
- **Subir Compose o Material.** El rediseño se hace sobre las versiones de hoy; subir es la
  [spec 028](../028-compose-upgrade/spec.md), que sigue aplazada.
- **Copiar el lienzo al píxel** donde la plataforma manda: el botón de Google, el de Apple, las alarmas
  de iOS, los selectores de fecha y hora, el teclado. Se integran con el estilo; no se redibujan.

## Historias de usuario

- Como persona que comparte el coche, quiero ver en el mapa quién lo aparcó sin leer nada, para saber a
  quién preguntar.
- Como persona que acaba de aparcar, quiero que la tarjeta me confirme que está guardado y me deje
  deshacerlo o poner la hora de fin ahí mismo.
- Como persona que abre la app por primera vez, quiero entender en tres pantallas qué hace y por qué me
  sirve, antes de que me pida una cuenta.
- Como persona que abre el detalle de un vehículo, quiero ver primero cómo está —dónde, quién, qué tiene
  pendiente— y llegar al resto sin recorrer una pantalla larguísima.
- Como Alberto, quiero que una pantalla nueva salga con el diseño usando los componentes del sistema,
  sin copiar colores ni medidas.

## Criterios de aceptación

**Fundamentos**

1. **Dado** cualquier pantalla, **cuando** se cambia entre claro y oscuro desde *Cuenta*, **entonces**
   todos sus colores salen de los tokens del lienzo para ese tema. Además, nada se mueve de sitio: es la
   regresión de la [spec 023](../023-tab-insets-after-theme-change/spec.md).
2. **Dado** el código de `presentation`, **cuando** se busca un color escrito a mano, **entonces** no
   hay ninguno. Los colores de marca y de persona viven en el tema.
3. **Dado** cualquier texto de la app, **entonces** va en Archivo, con los tamaños y pesos de los
   estilos del lienzo, igual en Android e iOS. La matrícula va en Inter.
4. **Dado** cualquier botón, chip, campo, fila, mosaico, selector de secciones, hoja, aviso o
   interruptor, **entonces** tiene la forma, el radio y la altura de su componente en el lienzo. En
   particular:
   - los botones miden 52 dp, con radio 18;
   - la acción principal va en negro;
   - guardar, en una hoja, va en azul.
5. **Dado** cualquier texto sobre su fondo, en los dos temas, **entonces** el contraste es de al menos
   4,5:1, o 3:1 si es grande. Todo lo que se toca mide al menos 48 dp, y TalkBack y VoiceOver leen lo
   mismo que hoy.

**Marca**

6. **Dado** el icono de la app en Android y en iOS, **entonces** es la K blanca de trazo redondeado
   dentro del filete, sobre el azul de la señal. En Android es un icono adaptable que respeta la
   máscara del fabricante.
7. **Dado** el arranque, **entonces** muestra el nuevo isotipo, nítido, en Android y en iOS. Sigue
   valiendo lo de la [spec 018](../018-splash/spec.md): es blanco y no se pixela.

**Mapa y aparcar**

8. **Dado** el mapa, en claro y en oscuro, **entonces** usa el estilo apagado del lienzo, y el logo de
   Google sigue a la vista.
9. **Dado** un vehículo aparcado, **entonces**:
   - su pin lleva el icono de su tipo y el avatar de quien aparcó, con su inicial y su color;
   - el pin del vehículo seleccionado va en azul y con su nombre;
   - el resto se ve más discreto;
   - en la ubicación predeterminada se ve la casa.

   Es igual en Android e iOS.
10. **Dada** una persona del grupo, **entonces** tiene el mismo color en el pin, en la tarjeta, en el
    detalle, en la lista y en *Miembros*, y en el móvil de cada miembro.
11. **Dado** el mapa con un vehículo, **cuando** se aparca, **entonces** la tarjeta pasa a «Aparcado
    aquí» con «Deshacer» y «Hora de fin». No aparece ningún aviso aparte, y aparcar sigue siendo un
    toque, con o sin cobertura, como hoy.
12. **Dada** la alarma del aparcamiento regulado en Android, **entonces** su pantalla completa sigue el
    diseño del lienzo, con «Detener» y «Posponer 5 min».

**Vehículos y detalle**

13. **Dado** *Vehículos* con cosas pendientes, **entonces** «Pendiente» se agrupa por vehículo, con
    cuántas tiene y las tres más urgentes. La chapita de la pestaña suma lo mismo que hoy.
14. **Dado** el detalle de un vehículo, **cuando** se abre, **entonces** muestra un resumen —mapa,
    matrícula, estado, quién aparcó y lo pendiente— y cuatro secciones: Estado, Historial, Datos y
    Miembros. Todo lo que hoy está en el detalle sigue estando, en alguna de ellas.

**Hojas, formularios y cuenta**

15. **Dadas** las hojas —incidencia, vencimiento, intervención, regulado, invitar—, los formularios de
    vehículo, «Unirme» y *Cuenta*, **entonces** siguen el lienzo y hacen lo mismo que hoy.
    `DraftTextField` sigue siendo el campo de toda hoja y diálogo
    ([spec 029](../029-text-fields-in-layers/spec.md)).

**Bienvenida y acceso**

16. **Dada** la app recién instalada, **cuando** se abre, **entonces** enseña el carrusel de tres pasos.
    «Saltar» y «Empezar» llevan a la entrada.
17. **Dado** que ya se vio el carrusel en ese móvil, **cuando** se vuelve a abrir la app sin sesión o se
    cierra sesión, **entonces** se va directo a la entrada, sin carrusel.
18. **Dada** la entrada, **entonces** «Crear cuenta» lleva al registro y «Ya tengo cuenta» a iniciar
    sesión, y desde los dos se vuelve atrás a la entrada.
19. **Dados** iniciar sesión y crear cuenta, **entonces**:
    - el botón de Google es el oficial, con sus normas;
    - el de Apple sale solo en iOS, y solo cuando exista el inicio de sesión con Apple, que hoy no
      existe;
    - debajo va el formulario con el email.

**Idiomas y plataformas**

20. **Dados** los textos nuevos —el carrusel, la entrada, «Aparcado aquí» y los de las secciones—,
    **entonces** están en español, inglés y francés.
21. **Dada** cualquier pantalla, **entonces** se ve igual en el emulador de Android, en el simulador de
    iOS, en el Xiaomi y en el iPhone de Alberto, salvo lo que la plataforma dibuja por su cuenta.

## Entrega por fases

El rediseño toca todas las pantallas, así que va por partes. Al terminar cada una, Alberto la prueba y
se commitea, y cada fase deja la app usable:

1. **Fundamentos y marca:**
   - los tokens en el tema, en claro y en oscuro;
   - las fuentes;
   - los componentes del sistema;
   - el logotipo, el icono de la app y el arranque.

   Solo con esto, todo lo que usa Material ya cambia de aspecto.
2. **Mapa y aparcar:**
   - el estilo del mapa;
   - los pines, con el avatar;
   - el color de persona;
   - la tarjeta y el momento de aparcar;
   - la ubicación predeterminada;
   - la alarma de Android.
3. **Vehículos y detalle:**
   - la lista, con «Pendiente» por vehículo;
   - el detalle, con el resumen y las cuatro secciones;
   - el historial de mantenimiento.
4. **Hojas, formularios y cuenta.**
5. **Bienvenida y acceso:**
   - el carrusel y la entrada;
   - iniciar sesión, registro, verificación y recuperar la contraseña;
   - los botones oficiales.

## Preguntas abiertas

Cada una queda cerrada en `design.md`.

1. ~~**¿Un PR o uno por fase?**~~ **Decidido: un PR al final**, con un commit por fase según Alberto las
   confirme. `main` nunca tiene media app rediseñada, y la spec sale como un commit, como dice el
   proceso.
2. **¿Material 3 debajo, o componentes propios?**

   Propuesta: Material 3 debajo, con los tokens volcados en su `ColorScheme`, `Typography` y `Shapes`.
   Lo que Material no tiene va en un `AparkTheme` propio, como ya hace `ExtraColors`:
   - el negro de acción;
   - el azul de marca;
   - el ámbar;
   - los colores de persona;
   - el espaciado;
   - las sombras.

   Componentes propios solo donde los de Material no dan la forma del lienzo:
   - los botones;
   - la matrícula;
   - los mosaicos;
   - el selector de secciones;
   - el avatar;
   - el pin.

   Así lo que hoy funciona —hojas, diálogos, selectores, accesibilidad— se queda.
3. **¿Cómo se asigna el color de una persona, sin guardarlo en ningún sitio?**
   - **Por su `uid`:** es estable en todos los móviles y para siempre, pero con cuatro colores dos
     miembros pueden coincidir.
   - **Por su orden en `memberIds`:** no coinciden hasta el quinto, pero si alguien sale del grupo, los
     de detrás cambian de color.

   Hay que elegir, o combinar las dos.
4. **¿Dónde se recuerda que ya se vio el carrusel?** Propuesta: en el DataStore del móvil, como el
   tema. Si se reinstala la app, se vuelve a ver, y es lo esperado.
5. **¿Cómo llegan los tokens del lienzo al código?** Se pueden copiar a mano, una vez, o generar el
   Kotlin desde un JSON. Son unos 30 colores por tema, 12 estilos de texto, 7 radios y 5 sombras.
6. **¿Cómo se dibuja el pin con el avatar en iOS?** Puede hacerse en Swift, como hoy la casa, o
   generarse la imagen en Kotlin y pasarla. Que sea idéntico en las dos plataformas es parte del
   criterio 9.
7. **¿Las fuentes van dentro de la app?** Archivo e Inter tienen licencia OFL. Hay que mirar cuánto
   pesan los pesos que se usan, que son 400 a 800.
8. ~~**¿Sube a 2.0.0?**~~ **Decidido: sí**, la versión pasa a 2.0.0 en el PR de esta spec, en
   `gradle/libs.versions.toml` y en `iosApp/Configuration/Config.xcconfig` a la vez.

## Fuera de alcance

- **Subir Compose o Material:** es la [spec 028](../028-compose-upgrade/spec.md).
- **El inicio de sesión con Apple:** necesita la cuenta de pago. Esta spec solo le deja su sitio en el
  diseño.
- **Las direcciones o la geocodificación.** La app sigue sin saber la calle, y el diseño no la enseña.
- **Tabletas, horizontal y widgets.**
- **Animaciones nuevas** más allá de las transiciones de hoy y las del momento de aparcar.
- **Las capturas y la ficha de las tiendas.** Saldrán de este diseño, pero son otra tarea.
