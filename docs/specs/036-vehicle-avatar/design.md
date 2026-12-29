# Design: Un avatar para cada vehículo, y abrir en el último que aparcaste

- **Spec**: [spec.md](spec.md)
- **Estado**: Aprobado (2026-12-28)
- **Tareas**: [tasks.md](tasks.md)

## Contexto

Con más de un vehículo es fácil aparcar el que no es: las tarjetas del mapa son iguales, el botón no dice
cuál, y la app se abre siempre en el primero de la lista. La spec está en
`docs/specs/036-vehicle-avatar/spec.md`. Decidido con Alberto:

- avatar **3D** teñido con el color del vehículo, **suelto a la derecha** en la tarjeta;
- también en **«Tus vehículos»**, en lugar del icono, y en el **detalle**, a la altura del nombre y la matrícula;
- la app se abre en **el último que aparcaste**, y vuelve a él tras **30 minutos** fuera.

En la rama `feature/vehicle-avatar`, sin commitear, ya hay un prototipo: los siete avatares, la tarjeta y el
generador (`tools/avatars/`).

**Un hallazgo que cambia el diseño.** Al cambiar de pestaña, Navigation 3 destruye el ViewModel de *Inicio* y
el estado guardado del carrusel (lo dice `TabShell.kt`, y lo confirma el código de la librería). Es decir, la
app no vuelve al primer vehículo solo al abrirse: también cada vez que se vuelve a la pestaña *Mapa*. Así que
lo que se está viendo no puede vivir en `HomeViewModel`.

## Datos y reglas

- **`vehicles.avatar`**, texto: `hatchback`, `sedan`, `wagon`, `suv`, `van`, `motorhome`, `motorcycle`, o `""` si
  nadie ha elegido. Sin migración: si falta, sale el del tipo.
- `VehicleAvatar` en `domain/model/VehicleAttributes.kt`, con `fromCode` (`null` si no se conoce), y
  `avatarFor(code, type)`, pura: el elegido o, si no hay, el del tipo. Sustituye a `VehicleSilhouette`.
- `Vehicle`, `VehicleDetails`, `details()` y `FirestoreVehicleRepository` (crear y editar) ganan `avatar`. No
  cuenta para `hasDetails`.
- **`firestore.rules`**: `avatarOk`, en crear y en editar solo si cambia, como los demás. Lo cambia el dueño.
- **En el móvil**, no en Firestore: el último vehículo aparcado, en DataStore, **con una clave por cuenta**.
  Dos métodos nuevos en `SettingsRepository`.

Las versiones anteriores siguen funcionando: ignoran el campo, y al editar solo escriben los suyos.

## Los avatares

- Cada uno son dos imágenes WebP de 640×320: `paint`, la carrocería en gris con su sombra, que se tiñe
  multiplicando; y `detail`, cristales, ruedas, luces y brillo. Unos 380 KB en total, dentro de la app.
- Se generan en el Mac con `tools/avatars` (Swift y Metal, sin dependencias). Las imágenes se commitean y la CI
  no las genera. Lleva al principio cómo se ejecuta.
- **Mejoras sobre el prototipo**: frontales distintos para los cuatro turismos; berlina con el maletero más
  marcado y familiar sin barras de techo, que ahora se confunden; sombra sin cortes en los bordes; y el negro
  algo aclarado, solo en el avatar, para que se vea en modo oscuro.

## Pantallas

`VehicleArt` pasa a `VehicleAvatarImage(avatar, color, modifier)`, en `presentation/components`. Decorativo: no
se anuncia.

- **Tarjeta del mapa** (`HomeScreen.kt`): como en el prototipo, un 20 % más pequeño: 118 dp de dibujo en un
  hueco de 94, que deja sitio al nombre (Alberto, tras probarlo). Con la letra grande encoge (`isLargeFont()`); el
  alto sigue saliendo de `cardHeight()`. «1 de 3» deja de verse, pero se sigue anunciando.
  - **El nombre encoge antes de cortarse**, de 24 a 16 sp (`FitOneLine`): con el avatar al lado, «Coche de
    Alberto» perdía dos letras. No vale el ajuste de Compose, `TextAutoSize.StepBased`: en iOS no encoge nunca,
    porque pregunta si la línea se ha cortado y allí la respuesta es siempre que no. Los botones y el título de
    las barras lo usaban, así que tampoco encogían en iOS; ahora sí.
- **«Aparcado aquí»**: el avatar se queda en el mismo sitio y con el mismo tamaño, con la marca de
  confirmación encima, en una esquina. A la izquierda, el texto de ahora. Hoy el círculo grande ocupa el hueco
  y no cabrían los dos.
- **«Tus vehículos»** (`VehicleRow`): el avatar, de unos 72 dp de ancho, donde estaba `SquareIcon`. Las filas de
  «Pendiente» conservan su icono.
- **Detalle** (`VehicleDetailScreen`): el nombre y la matrícula a la izquierda y el avatar a la derecha, de unos
  112 dp. «Seat Ibiza · Rojo · Híbrido» pasa debajo, a todo el ancho: al lado de la matrícula ya no cabría. Con
  la letra grande, el avatar va encima del nombre.
- **Formulario** (`VehicleForm.kt`): una sección «Avatar», con los siete en una rejilla de tres columnas, y debajo
  «Color», **que sale de «Más datos»**. Van después de la matriculación: a la vista también al crear, y sin
  retrasar lo obligatorio, que está arriba.
  - `VehicleFormEvent.AvatarSelected` en el reducer; cambiar de tipo deja `avatar` en `""`.
  - Siempre hay uno marcado: el elegido o el del tipo.
- Textos en es, en y fr: los siete nombres, «Avatar» y el botón «Aparcar %1$s». La pista de «Más datos» deja de
  nombrar el color.

## Abrir en el último que aparcaste

- **`vehicleToOpen(vehicles, requested, shown, lastParked, userId)`**, pura, en `presentation/home`. El primero que
  exista de esta lista:
  1. el del aviso que se ha tocado;
  2. el que se estaba viendo;
  3. el último que aparcaste con este móvil;
  4. el que tenga tu aparcamiento más reciente;
  5. el primero de la lista.
- **`MapSelection`**, un `single` de Koin: guarda en memoria, por cuenta, el vehículo que se está viendo. Así
  sobrevive al cambio de pestaña.
  - `TabShell` le dice cuándo la app pasa a segundo plano y cuándo vuelve (`LifecycleStartEffect`).
  - Si han pasado 30 minutos, olvida lo que se veía y avisa a `HomeViewModel`, que elige otra vez.
- **`HomeViewModel`** elige con la primera lista que llega. El vehículo de un aviso (`focusVehicleId`) pasa a ser
  un evento suyo, en vez de mover el carrusel desde la pantalla: así no se ve antes otra tarjeta.
- **Guardar el último**: antes de escribir el aparcamiento, porque sin conexión la escritura no termina. Si falla o
  se pulsa «Deshacer», vuelve el anterior. Los cuatro caminos (GPS, plaza, arrastrar y mantener pulsado) pasan
  por `HomeViewModel`.
- **Sin parpadeo** (criterio 20): el carrusel no se compone hasta que hay lista, y nace ya en su página. Mientras,
  se reserva su alto, para que el mapa no se mueva. Si la lista falla, sale «Añadir», como hoy.

## Riesgos

- **El carrusel es delicado**: las specs 016 y 017 corrigieron ahí varios fallos. Se repasan los suyos:
  reordenar, borrar, tocar un pin, volver del detalle y la cámara.
- **iOS**: falta ver los avatares teñidos y el regreso desde segundo plano. Se comprueba en el simulador.
- **La lista pierde unos 30 dp de texto**: a 360 dp de ancho, la frase y la matrícula se cortarán antes. Se mira, y
  si hace falta se reduce el avatar.

## Versión

Se queda en la **2.2.0 (10)**, que aún no se ha distribuido.

## Fases

1. `design.md` y `tasks.md`; la spec, aprobada.
2. Datos, reglas y sus tests. Reglas en `apark-dev`.
3. Mejorar los avatares, y enseñárselos a Alberto antes de seguir.
4. Tarjeta, lista, detalle y formulario.
5. Abrir en el último aparcado.
6. Quitar el prototipo: `CardGalleryActivity` y `src/debug/AndroidManifest.xml`.
7. Alberto lo prueba; después documentación (`AGENTS.md`, `DATA-MODEL.md`, `ROADMAP.md`, `CHANGELOG.md`), commit y
   PR. Producción, cuando él lo pida: las reglas antes que las apps.

El borrador de la spec 034 sigue sin commitear.

## Verificación

**Yo:**
- Tests de Kotlin: `avatarFor`, el reducer (cambiar de tipo, conservar un código desconocido), `vehicleToOpen` con
  cada caso, y `MapSelection` a los 29 y a los 30 minutos y con otra cuenta.
- `vehicles.rules.test.ts`: cada código, uno inventado, un miembro que lo intenta, y crear sin el campo.
- `testDebugUnitTest`, `assembleDebug` y las dos compilaciones de iOS en una sola invocación; los tests de
  `tools` a la vez; y `xcodebuild`.
- En `emulator-5554` y en el simulador, contra los emuladores de Firebase: las cuatro pantallas en claro y oscuro,
  con la letra a 1.0 y 2.0; los 12 colores; y el nombre de cada avatar con `uiautomator`.
- Abrir en el último: aparcar el segundo, cerrar y abrir; deshacer; que otro miembro lo aparque después; cambiar
  de pestaña; sin conexión; y desde un aviso. Los 30 minutos, bajando el valor un momento para la prueba.

**Alberto:**
- El aspecto de los avatares (fase 3) y de las pantallas, en su iPhone y en Android.
- Que lo pruebe quien tuvo el problema.
