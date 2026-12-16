# Design: El rediseño visual

- **Spec**: [spec.md](spec.md) — aprobada
- **Tareas**: [tasks.md](tasks.md)
- **Rama**: `feature/redesign`, que sale de `main` con el #65.
- **Referencia visual**: el lienzo https://claude.ai/artifact/ArCAPHMnTC35uq6kszz3xB. Sus tokens y la
  medida de cada componente están en `project/tokens.css`.

## Contexto

La app es Material 3 de serie y parece una plantilla. Las fases 1 a 3 de la consultoría dejaron el
diseño cerrado en el lienzo: la dirección «Señal», con el avatar de quien aparcó dentro del pin y
radios suaves. Esta spec lo lleva a Compose en Android e iOS, sin tocar datos.

Ya decidido con Alberto:
- **un PR al final**, con un commit por fase según él las confirme;
- **la versión pasa a 2.0.0**, con `versionCode` 8.

Lo que dijo la exploración:
- **El tema** son 674 líneas generadas por Material Theme Builder: `Color.kt` tiene seis esquemas, de
  los que solo se usan dos; `Type.kt` usa la fuente del sistema. Hay `ExtraColors` como precedente de
  colores propios en un `CompositionLocal`. En `presentation` **solo hay 22 colores escritos a mano**,
  y están en `IncidentUi.kt` y `VehicleAttributeUi.kt`: casi todo pasa ya por el tema.
- **Los pines no son iguales en las dos plataformas:**
  - en Android se dibujan en `VehiclePin.kt` (`androidMain`, un `Canvas` dentro de `MarkerComposable`);
  - en iOS, Swift usa `GMSMarker.markerImage(with:)` y `markerImageAtPlace`, dentro de
    `iosMapUpdateMarkers` en `iOSApp.swift`.
- **El estilo del mapa**: solo hay uno oscuro, `darkMapStyleJson` en `MapStyle.kt`; en claro sale el de
  Google tal cual.
- **El aparcamiento se confirma con un `Snackbar`** de «Deshacer», que sale de
  `HomeUiState.locationUpdateSuccessData`.
- **El detalle** es un `Column` con seis secciones seguidas: dónde está, incidencias, vencimientos,
  mantenimiento, datos y miembros. «Ver todo» abre `MaintenanceHistory`, otro destino.
- **El acceso**: `RootNavigation` arranca en `Splash` y va a `Login`; el cierre de sesión
  (`goToLogin`) también va a `Login`.
- **Las preferencias** están en el DataStore, con `DataStoreSettingsRepository` y la clave
  `theme_mode`.
- **Quién aparcó** está en `ParkedBy(uid, name, email)`. Los miembros son `memberIds`, el mismo array en
  todos los móviles.
- **Android admite desde la API 24**, así que el icono adaptable no basta: hacen falta también los PNG
  en `mipmap-*`. iOS tiene un único `appstore.png` de 1024 y un `AdaptiveLogo` para la pantalla de
  arranque.
- **`AppleSignInButton` ya se muestra en iOS**, aunque el inicio con Apple no está activado.

## Las preguntas abiertas de la spec

1. **Un PR:** ya decidido.
2. **Material 3 debajo, y lo que falte en un tema propio.**
   - `AparKTheme` sigue siendo la entrada. Vuelca los tokens en el `ColorScheme`, la `Typography` y
     las `Shapes` de Material, y además da `LocalAparkColors`, `LocalAparkType`, `LocalAparkSpacing` y
     `LocalAparkElevation`. Como `MaterialTheme`, es a la vez la función y el objeto con el que se
     leen: `AparKTheme.colors`, `.type`, `.spacing` y `.elevation`.
   - **El reparto de colores en Material:**

     | Material | Token |
     |----------|-------|
     | `primary` | `action`, el negro |
     | `secondary` | `brand` |
     | `tertiary` | `warn` |
     | `error` | `danger` |
     | `background` | `bg-base` |
     | `surface` | `bg-surface` |
     | `surfaceContainer*` y `surfaceVariant` | `bg-subtle` |
     | `onSurfaceVariant` | `text-secondary` |
     | `outline` | `border-strong` |
     | `outlineVariant` | `border-subtle` |

     Así lo que es de Material —hojas, diálogos, selectores de fecha y hora, accesibilidad— cambia de
     aspecto solo.
   - **`ExtraColors` desaparece** y su `success` pasa a `brand`.
   - **Componentes propios solo donde Material no da la forma**, todos en `presentation/components`:
     - los botones;
     - el chip;
     - el avatar;
     - la matrícula;
     - los mosaicos;
     - el selector de secciones;
     - la fila;
     - el campo;
     - la hoja;
     - el botón redondo;
     - el logo;
     - el pin.
3. **El color de cada persona sale de su posición en `memberIds`.**
   - Hay 4 colores, que se repiten a partir del quinto miembro.
   - Si quien aparcó ya no es miembro, va en gris.
   - Es el mismo en todos los móviles, porque el array es el mismo, y no coinciden dos hasta el
     quinto. Si alguien sale, los de detrás cambian de color: se acepta, porque pasa poco y no confunde.
   - Va en funciones puras, en `domain/model/Person.kt`:
     - `personSlot(uid, memberIds): Int?`;
     - `initialOf(name, email): String`, con la primera letra del nombre, o si no del email, en
       mayúscula, y «?» si no hay ninguna.
4. **Que ya se vio el carrusel** se guarda en el DataStore con la clave `welcome_seen`, en
   `SettingsRepository`, junto al tema.
5. **Los tokens se copian a mano**, una vez, a `ui/theme/Tokens.kt`. Son unos 70 valores, y un generador
   sería más código que ellos. `tokens.css` queda como la referencia, y un test de contraste protege
   los pares de texto y fondo.
6. **El pin se dibuja en Kotlin común, también para iOS.**
   - `drawVehiclePin(spec, textMeasurer, painters)` es una función sobre `DrawScope`, en `commonMain`.
   - **En Android** la llama un `Canvas` dentro de `MarkerComposable`, como hoy.
   - **En iOS**, `AparKMap.ios.kt` la pinta sobre un `ImageBitmap`
     (`CanvasDrawScope`), la convierte a PNG con Skia y crea el `UIImage` con la escala de la pantalla.
     El marcador que recibe Swift trae ese `icon`.
   - Swift pierde `markerImageAtPlace` y el `markerImage` de Google. `isOnMarker` pasa a usar el
     tamaño de la imagen, e `isOnPin` el de las constantes nuevas.
   - **Así es idéntico por construcción**: es el criterio 9.
7. **Las fuentes van dentro de la app,** en `composeResources/font/`:
   - Archivo 400, 500, 600, 700 y 800, estáticas;
   - Inter 700, para la matrícula.

   Las dos tienen licencia OFL y se bajan del repositorio oficial de Google Fonts. **Antes de bajarlas
   te pediré permiso, con los nombres y el tamaño.**
8. **2.0.0:** ya decidido. Se cambia a la vez en `gradle/libs.versions.toml` y en
   `iosApp/Configuration/Config.xcconfig`.

## Otras decisiones

- **Los iconos son los Material Outlined**, que ya están en el proyecto (`materialIconsExtended`): son de
  línea, como los del lienzo. No se añade ninguna librería.
- **La chapita de la tarjeta del mapa pasa a «N pendientes»** (en ámbar), en lugar de un icono por tipo
  de incidencia (spec 022).
  - Suma las incidencias abiertas y los vencimientos que avisan, como la chapita de la pestaña.
  - Lo calcula la misma función que ya usan *Vehículos* y la chapita (`pendingOf`), sobre los mismos
    listeners, que Firestore comparte.
  - Al tocarla se abre el detalle en «Estado».
- **«Aparcado aquí»** es un estado de la tarjeta, no un aviso:
  - **Lo activa** el mismo `locationUpdateSuccessData` que hoy abre el `Snackbar`.
  - **Se cierra** al tocar «Deshacer», al cambiar de vehículo en el carrusel, al salir de la pestaña o
    a los 15 segundos.
  - **«Hora de fin»** abre `RegulatedParkingSheet`.
  - **Los errores** siguen saliendo en un `Snackbar`, ya con el diseño nuevo.
- **El mini mapa del detalle** es `expect fun MiniMap(location, pin)`, sin gestos y con el estilo
  apagado:
  - en Android, `GoogleMap` en *lite mode*, que es una imagen fija y no cuesta nada;
  - en iOS, un `GMSMapView` pequeño sin delegado y sin gestos. Es independiente de los otros dos, y no
    comparte referencia ni delegado, como pide `AGENTS.md`.
- **El historial de mantenimiento entra en la sección «Historial»** del detalle, agrupado por año.
  El destino `MaintenanceHistory` desaparece, y con él `MaintenanceHistoryScreen` como pantalla; su
  lista se reutiliza.
- **La ubicación propia** sigue siendo el punto azul del SDK: no se puede reestilizar en iOS sin
  dibujarla a mano, y no aporta.
- **El botón de Apple** solo se compone si `appleSignInEnabled` es `true`, una constante en `iosMain`
  que hoy vale `false` y remite a la spec 012. Hoy se ve pero no funciona.
- **El botón de Google** sigue las normas de marca de Google: su logo (`ic_google_24.svg`), el texto
  «Continuar con Google», su contorno y su altura. Comparte la forma con el de Apple.

## Fase 1 — Fundamentos y marca

**El tema, en `ui/theme/`:**
- **`Tokens.kt`**:
  - las paletas clara y oscura de `tokens.css`;
  - las 7 medidas de radio;
  - el espaciado;
  - las 5 sombras, como elevación y alfa.
- **`AparkColors`**:
  - todos los tokens;
  - `person(slot)` y `personNeutral`;
  - **`brandFill`**, nuevo: en oscuro, el azul que se lee sobre negro (`#4D7EFF`) no sirve de fondo para
    un texto blanco (3,7:1), así que los rellenos azules —el botón de guardar, la cabeza del pin— usan
    `#2E68FF`.
- **Seis colores del lienzo se ajustan** para llegar a 4,5:1 sin cambiar el tono:
  - en claro, el terciario (`#9AA0A8` → `#6E7580`), el azul suave (`#E6EDFF` → `#EAF0FF`) y la
    persona 2 (`#0D9488` → `#0C8378`);
  - en oscuro, el terciario (`#6E727A` → `#7D828A`) y el azul suave (`#14204A` → `#111A3D`).

  El lienzo se actualizó con ellos. `ContrastTest` los protege.
- **`Type.kt`**:
  - `FontFamily` de Archivo con `Font(Res.font.…)`, que es `@Composable`, así que la tipografía se
    construye dentro de `AparKTheme`;
  - los 12 estilos del lienzo, repartidos en la `Typography` de Material;
  - `AparkType` para los que Material no tiene, como la matrícula o la etiqueta.
- **Las `Shapes` de Material**, según qué componente usa cada hueco: `extraSmall` 8 (menús), `small`
  14 (chips), `medium` 20 (tarjetas), `large` 26, `extraLarge` 32 (hojas y diálogos). `AparkRadius`
  tiene los ocho radios del lienzo, con el del campo, 16.
- **`Theme.kt`**:
  - solo dos esquemas;
  - el mismo `LocalIsDarkTheme`.
- **Se borran** `Color.kt` y `ExtraColors.kt`.

**Los componentes, en `presentation/components/`:**
- **`AparkButton`**:
  - variantes Primary, Brand, Tonal, Outline, Danger y Ghost;
  - 52 dp de alto y radio 18; la versión pequeña, 40 dp;
  - una opción de ancho completo.

  Sustituye a `StandardAparKButton` y a `StandardAparKTextButton`.
- **`RoundIconButton`**: el botón redondo de 40 dp.
- **`AparkChip`**: neutro, brand, warn, danger y seleccionable.
- **`PersonAvatar`**, en 20, 24, 32 y 44.
- **`Plate`**.
- **`Tile`** y `TileRow`.
- **`SegmentedControl`**.
- **`AparkRow`** y `RowGroup`.
- **`AparkSheet`**, que envuelve `ModalBottomSheet` con radio 32 y su asa.
- **El estilo del campo** (`AparkFieldDefaults`), que aplican `DraftTextField`, `PasswordField` y
  `DateField`: radio 16, fondo de superficie, borde gris y el foco en `brand`.
  - **La etiqueta se queda dentro**, la de Material, y no encima como en el lienzo. Encima, fuera del
    campo, TalkBack ya no la lee con él: el campo es un nodo aparte y se queda sin nombre (comprobado
    con `uiautomator dump`: dentro es hija del `EditText`, encima es un nodo suelto). Material solo
    pone la etiqueta encima como suya (`labelPosition = TextFieldLabelPosition.Above()`) en la
    variante con `TextFieldState`, y estos campos usan `TextFieldValue` por la spec 029.
  - **El arreglo de raíz** es pasar los campos a `TextFieldState`, la API pensada justo para el
    problema del teclado de iOS de la 029. Se decide en la fase 4: tocar ese arreglo solo se puede
    comprobar en el iPhone de Alberto, porque el simulador pega el texto en vez de teclearlo.
- **El `Snackbar`**: oscuro, con la acción en `snack-action`.
- **`AparkBottomNavigationBar`**, reestilizada. Las chapitas y su accesibilidad, como hoy.

**La marca:**
- **`AparkMark(size)`**:
  - la K como tres trazos redondeados, viewBox 44×62 y trazo 14;
  - sobre el cuadrado azul;
  - con el filete blanco a 6,5 % del borde y 3,4 % de grosor.
- **`AparkWordmark`**: «Apar» en Archivo 800, más la K.
- **`tools/brand/`**:
  - `apark-mark.svg` y `apark-icon.svg`, como fuente de la marca;
  - `render-icons.swift`, que con AppKit genera los PNG de `mipmap-*` (48 a 192), el `appstore.png` de
    1024 de iOS y el `AdaptiveLogo` en @1x, @2x y @3x. No tiene dependencias, y se vuelve a ejecutar
    si cambia la marca.
- **Android**:
  - `ic_launcher_foreground.xml`, en vector: la K y el filete dentro de la zona segura de 66 dp;
  - el fondo, azul;
  - una capa `<monochrome>` para los iconos con tema de Android 13;
  - `splash_logo.xml` redibujado, de 288 dp con la marca dentro del círculo de 192 (spec 018).
- **iOS**: `appstore.png` a sangre, porque iOS recorta las esquinas, y `AdaptiveLogo` para
  `Launch Screen.storyboard`.

**La barra de estado de Android**: `SystemBarsAppearance(darkTheme)`, un `expect` que `AparKTheme`
llama con su tema. En Android pone los iconos de las barras según el tema de la app: hasta ahora
`enableEdgeToEdge()` los ponía según el del sistema, y con el móvil en oscuro y la app en claro salían
blancos sobre blanco. Venía de antes, desde que existe el selector de tema. En iOS no hace nada, porque
Compose ya lo hace bien.

**La versión**: 2.0.0, con `versionCode` 8.

Al terminar esta fase, todo lo que es de Material ya tiene el aspecto nuevo.

## Fase 2 — Mapa y aparcar

- **`MapStyle.kt`**:
  - un `lightMapStyleJson` apagado, con los colores `map-*` y los puntos de interés apagados;
  - el oscuro, alineado con los tokens.

  Android pone siempre `mapStyleOptions`, y Swift siempre llama a `applyMapStyle`, sin quitar
  `overrideUserInterfaceStyle`.
- **`domain/model/Person.kt`**, con sus tests.
- **El pin en común**, en `presentation/components/VehiclePin.kt`, que pasa de `androidMain` a
  `commonMain`:
  - **seleccionado**: cabeza de 50 con radio 19, azul, un anillo de superficie de 3 y el icono del tipo,
    que sale de `VehicleAttributeUi`; el avatar de 20 abajo a la derecha, la punta y la sombra en
    elipse; y la etiqueta con el nombre encima;
  - **los demás**: 34 con radio 13, superficie y borde;
  - **en la ubicación predeterminada**: superficie con anillo azul y la casa.

  En iOS, `AparKMap.ios.kt` genera la imagen como se explica arriba, y `iOSApp.swift` asigna
  `marker.icon` y `groundAnchor (0.5, 1)`.
- **`VehicleCard`, en `HomeScreen`**:
  - el nombre y «1 de 3»;
  - `ShortParkedText` con el avatar;
  - los chips de regulado y de «N pendientes»;
  - «Aparcar aquí» en Primary y la ubicación predeterminada en Tonal;
  - el estado «Aparcado aquí» descrito arriba.

  `CardMinHeight` se vuelve a medir, contando 52 por cada botón.
- **El logo flotante arriba a la izquierda del mapa**, que es solo decorativo (no se enfoca).
- **`DefaultPlaceScreen` y `PlacePickerMap`**: el pin central es el nuevo de la casa.
- **`ParkingAlarmActivity`**, que ya es Compose:
  - envuelta en `AparKTheme`;
  - fondo azul, la hora grande y el chip de quién aparcó;
  - «Detener» en blanco y «Posponer 5 min» translúcido.

**Lo que se decidió al implementarla:**
- **`HomeViewModel` también escucha los vencimientos** (`ObserveVehicleRemindersUseCase`), con
  `todayFlow`. Para cada vehículo calcula con `pendingCount` lo mismo que la chapita de la pestaña, y lo
  guarda en `HomeUiState.pendingCounts`.
- **`cardIncidents` (spec 020) y sus tests desaparecen**, porque la tarjeta ya no pinta un icono por
  tipo. `IncidentTypeIcon` se queda, porque lo usan las secciones del detalle.
- **`JustParked` sustituye a `UndoLocationData`.** El aviso de éxito al aparcar se va, y con él el texto
  `success_location_updated`.
- **«Deshacer» ya no espera a la escritura**, como no espera aparcar en la ubicación predeterminada.
  Antes desactivaba los botones hasta que el servidor confirmaba, y sin conexión no confirmaba nunca.
  Con «Deshacer» a la vista en la tarjeta, se notaba más.
- **El pin de la ubicación predeterminada** del mapa de elegir es el mismo dibujo, con la punta en el
  centro.
- **La alarma de Android** usa los colores fijos de la marca y el tema oscuro, este solo para que los
  iconos de la barra de estado salgan blancos sobre el azul.
- **Los mapas no pintan edificios** (`isBuildingsEnabled` en Swift, `isBuildingEnabled` en Android). En
  iOS los dibuja el SDK sin hacer caso del estilo JSON, y en el centro de una ciudad teñían manzanas
  enteras de crema en claro y de azul en oscuro. Se apagan en las dos plataformas para que el mapa sea
  el mismo.

## Fase 3 — Vehículos y detalle

- **`VehiclesScreen`**: las filas con el avatar de quien aparcó, la matrícula y su estado.
- **`PendingSection`**:
  - agrupa con `groupPending(items): List<PendingGroup>`, una función pura con su test;
  - la cabecera dice el vehículo y cuántas cosas tiene;
  - debajo van las tres más urgentes: los vencimientos por fecha, y luego las incidencias;
  - «Ver todo» abre el detalle;
  - el truco de `requestScrollToItem(0)` se mantiene.
- **`VehicleDetailScreen`**:
  - **el resumen**: `MiniMap`, el nombre, la matrícula, `ParkedText` con el avatar, y mosaicos de
    pendientes, regulado y kilómetros;
  - **`SegmentedControl`**, con la sección guardada en `rememberSaveable`. El ViewModel no cambia;
  - **Estado**: dónde está —ubicación predeterminada y regulado—, las incidencias y los vencimientos;
  - **Historial**: la lista por años de `MaintenanceHistoryScreen`, más «Añadir»;
  - **Datos**: `DataSection`;
  - **Miembros**: `MembersSection`, invitar, y al final salir o borrar el vehículo.
- **Fuera**: el destino `MaintenanceHistory`, su entrada en `TabShell` y la llamada `onOpenMaintenance`.

**Lo que se decidió al implementarla:**
- **Las escuchas de incidencias, vencimientos y mantenimiento las arranca el detalle**, no su sección,
  porque los mosaicos del resumen las necesitan se vea la sección que se vea. Los tres `Started` ignoran
  un segundo aviso para el mismo vehículo, así que no se duplican. Los ViewModels son los mismos que
  piden las secciones, porque son de la misma entrada de navegación.
- **Los avisos y las hojas del mantenimiento** (`MaintenanceMessages`, `MaintenanceSheets`) también
  viven en la pantalla: «Hecho» en un vencimiento abre el formulario desde «Estado».
- **«Estado» mantiene los vencimientos y las incidencias en dos bloques**, como hasta ahora, y no
  mezclados en una lista como en el lienzo. Mezclarlos habría tocado dos secciones con sus propias hojas
  y acciones («Hecho», «Resolver», «Deshacer»), sin cambiar lo que se ve de un vistazo, que ya lo da el
  resumen.
- **La ubicación predeterminada pasa a «Datos»**, como en el lienzo. «Ver en el mapa» es el propio mini
  mapa.
- **Los mosaicos del resumen**: la hora de fin del regulado, que al tocarla abre su hoja; las
  incidencias abiertas, en ámbar si hay; y el próximo vencimiento, en rojo si venció.
- **«Pendiente», en *Vehículos***, se agrupa con `groupPending`, en `domain/model/PendingIncidents.kt`,
  junto a `pendingOf`. *Después de la 2.0.0 se deshizo*: con los testers se echó de menos la lista de
  antes, con lo que urge primero sea del vehículo que sea. Volvió a ser una lista, ya con `AparkRow`, y
  `groupPending` desapareció.
- **La lista de vehículos** va en un grupo; al ordenar, cada vehículo vuelve a ser un elemento suelto
  de la lista, que es lo que necesita la librería para arrastrarlos.
- **`reminderColor` y `SectionTitle` usan los tokens**: el ámbar como texto sobre blanco no se leía, y
  los títulos son el `.sec-t` del lienzo.

## Fase 4 — Hojas, formularios y cuenta

- **Todas las hojas pasan a `AparkSheet`**, con los componentes nuevos: incidencia, vencimiento,
  intervención, regulado, invitar y cualquier otra hoja de mantenimiento o de vencimiento.
- **Los diálogos**: `AparKConfirmDialog` y `InviteDialog`.
- **Los formularios**: `VehicleForm`, que es compartido, `AddVehicleScreen` (crear y unirme) y
  `EditVehicleScreen`.
- **La cuenta**: `AccountScreen`, `ChangeEmail`, `ChangePassword` y `DeleteAccount`.
- Es sobre todo cambiar componentes; los ViewModels no se tocan.

**Lo que se decidió al implementarla:**
- **`AparkFormSheet`** reúne lo que repetía cada hoja desde las specs 019 y 029: la cabecera del lienzo
  (título, vehículo y cerrar), los márgenes del teclado en iOS (`sheetShrinksAboveKeyboard`), cerrar el
  teclado al tocar fuera, y si se desplaza entera o solo una parte. Cerrar con la «×» baja la hoja con
  su animación. `DraftTextField` sigue siendo el campo de toda hoja y diálogo.
- **Invitar pasa de diálogo a hoja**, como en el lienzo: el código en grande en dos bloques de cuatro,
  «Compartir» y «Copiar», y los tres pasos de cómo se une la otra persona.
- **Los diálogos que quedan** (confirmar, «Hecho», el nombre) usan `AparkDialog`: el `AlertDialog` de
  Material con la superficie y los botones del lienzo. Los selectores de fecha y hora siguen siendo los
  de Material, que ya toman los colores del tema.
- **Las filas de vencimientos e incidencias** son `AparkRow` en un grupo, con «Hecho» y «Resolver» al
  final, y «Añadir» y «Reportar incidencia» junto al título de su bloque. Tocar un vencimiento lo edita,
  y **«Borrar» está en esa hoja**; el menú de tres puntos queda solo para borrar una incidencia.
- **Los colores por categoría de las incidencias desaparecen**: los iconos van en el color del texto, y
  la urgencia la dicen la chapita y los mosaicos. Los chips del formulario son los del lienzo, y
  «Personalizada» cierra la última categoría, en azul.
- **Los iconos de tipo** (incidencias, vencimientos, mantenimiento) pasan a Material Outlined, de línea.
- **Los colores de la carrocería y de la pegatina de la DGT** se mudan a `ui/theme/RealWorldColors.kt`:
  son de cosas reales, no del tema, pero así en `presentation` no queda ningún `Color(0x` (criterio 2).
  `VehicleAvatar`, que ya nadie usaba, se va.
- **«Nuevo vehículo»** sigue el lienzo: cerrar arriba, «Crear uno / Tengo un código» en el selector de
  secciones, y el botón fijo abajo. El código va en ocho casillas que dibujan un campo de verdad,
  escondido debajo: el teclado, pegar y el lector de pantalla funcionan como en cualquier campo.
- **«Editar vehículo»** lleva «Guardar» arriba a la derecha. Las pantallas de paso comparten
  `AparkTopBar`: atrás o cerrar, y el título en medio.
- **La etiqueta de los campos sigue dentro**, la de Material. Llevarla encima, como el lienzo, pide
  pasar los campos a `TextFieldState`; queda como decisión para Alberto, porque toca el arreglo del
  teclado de iOS de la spec 029 y solo se puede probar en su iPhone.
- ***Cuenta*** enseña la versión al pie (`appVersionName`, `expect`/`actual`), y su inicial va en el
  azul de la marca, en blanco, no en un color de persona: ese depende de cada vehículo.
- **Los chips de elegir se anuncian como casillas** (`Role.Checkbox`), igual que el `FilterChip`. Con
  `Role.RadioButton`, Android deja de ofrecer la pulsación en la opción ya elegida, y en el formulario
  de vehículo las opciones se desmarcan.
- **El campo del código lleva su nombre y su ayuda dentro**, en su `decorationBox`. Un
  `contentDescription` puesto en un `BasicTextField` no llega al nodo del campo (`uiautomator dump` lo
  daba vacío); lo que se dibuja dentro sí, igual que la etiqueta de Material.
- **El borde de las muestras de color es el del tema**: uno negro translúcido no separaba el negro del
  fondo oscuro.

## Fase 5 — Bienvenida y acceso

- **Destinos nuevos en `Destiny.kt`**: `Welcome` y `Entry`.
- **`SplashScreen`**: sin sesión, va a `Welcome` si `welcome_seen` es `false`, y a `Entry` en otro caso.
- **`goToLogin`** pasa a ser `goToEntry`.
- **`WelcomeScreen`**:
  - un `HorizontalPager` de 3 páginas;
  - las escenas se componen con el pin, las tarjetas y las filas del sistema, no son imágenes;
  - «Saltar», «Siguiente» y «Empezar»;
  - al salir guarda `welcome_seen`.
- **`EntryScreen`**: el logo y el logotipo sobre azul, con las líneas del mapa al 9 %, «Crear cuenta» y
  «Ya tengo cuenta».
- **`LoginScreen` y `RegisterScreen`**:
  - la flecha atrás vuelve a `Entry`;
  - arriba los botones sociales, luego «o con tu email» y el formulario.
- **`EmailVerificationScreen` y `ResetPasswordScreen`**, con el diseño nuevo.
- **Los textos nuevos**, en `values`, `values-en` y `values-fr`, sin escapar apóstrofos.

**Lo que se decidió al implementarla:**
- **Google y Apple salen de `LoginViewModel` a `SocialLoginViewModel`**, para que «Crear cuenta» lleve
  los mismos botones sin repetir la lógica. Con una cuenta social, entrar y registrarse son lo mismo.
  Los dos botones son `SocialButton`: con borde, el logo de su marca y su texto.
- **La decisión de arranque es `startDestination`**, una función pura con su test: con sesión y el
  email verificado, a la app; si no, al carrusel la primera vez y a la entrada las demás.
- **`welcome_seen` se escribe antes de navegar**, esperando a que termine: al salir del carrusel la
  pila se vacía y su ViewModel se destruye, y con él una escritura lanzada en `viewModelScope`.
- **Las escenas del carrusel se dibujan con el pin, las filas y `MapSketch`**, las calles del lienzo
  en un `Canvas`; son decorativas para el lector de pantalla. Los puntos se anuncian como «Paso 1 de 3».
- **Sobre el azul, los iconos de la barra de estado van en blanco** en Android (`LightStatusBarIcons`),
  también con el tema claro. En iOS el estilo lo decide Compose, y el texto oscuro se lee.
- **«Usar otro email»** deja la pila en entrada → iniciar sesión: atrás ya no vuelve a la verificación,
  con la sesión ya cerrada.
- **Crear cuenta mantiene la confirmación de la contraseña**, que el lienzo no dibuja: quitarla cambia
  lo que valida el ViewModel. Y no lleva la línea de las condiciones y la privacidad: aún no hay
  política publicada a la que enlazar (`ROADMAP.md`). En su lugar, «¿Ya tienes cuenta? Inicia sesión».
- **La verificación pierde la animación Lottie** por el sobre con el isotipo del lienzo, y con ella se
  van Compottie y `email_animation.json`, que no usaba nadie más.
- **`StandardAparKButton` desaparece**; `StandardAparKTextButton` se queda para «Ordenar», «Hecho» y
  «Reintentar», al tamaño del texto.

**Ajustes de Alberto tras probar la fase 5:**
- **Las tarjetas del mapa se quedan como tarjetas**, aunque el lienzo las dibuja como una hoja pegada
  abajo. Fue un descuido del plan de la fase 2, y Alberto prefirió dejarlas así.
- **La ubicación predeterminada se descubre donde sirve, no en el detalle.** Ponerla arriba de «Estado»
  quitaba sitio a lo que más se mira, así que su fila sigue en «Datos» (y sin ella dice para qué sirve),
  y además:
  - **la tarjeta del mapa**, si el vehículo no la tiene, ocupa el hueco de su botón con un botón con
    solo la casa —«Añadir la ubicación predeterminada» para el lector de pantalla—, que lleva a
    elegirla; al ponerla, ese botón pasa a ser el de aparcar allí, con su nombre;
  - **puede quedarse sin nombre**: el campo empieza vacío, «Garaje» solo se sugiere, y vacío se guarda
    vacío. Entonces el botón de la tarjeta se queda con la casa sola, la fila de «Datos» dice «Sin
    nombre» y los textos la llaman «su plaza» («Su plaza · hace 5 min»). **Las reglas cambian** para
    admitir `name == ''` (solo espacios, no), con sus tests;
  - **al crear un vehículo**, antes de volver, una hoja pregunta «¿Dónde lo dejas normalmente?», con
    «Elegir en el mapa» y «Ahora no». Para eso `createVehicle` devuelve el id del vehículo nuevo.
- **Invitar también está arriba, junto a editar**, con el icono de compartir, solo para el dueño. El
  botón de «Miembros» se queda.
- **El mosaico del regulado dice «Estacionamiento regulado»**, no «Fin del regulado». Las etiquetas de
  los mosaicos pueden ocupar dos líneas, y `TileRow` iguala la altura de todos.

## Documentación (al final)

- **La spec**: `design.md` (este plan) y `tasks.md`.
- **`AGENTS.md`**:
  - **reescribir los avisos que quedan obsoletos:**
    - «Every Android vehicle pin is a `MarkerComposable`…»;
    - el pin de iOS en Swift;
    - «iOS map follows the system appearance…»;
  - **añadir:**
    - los tokens y `AparkTheme`;
    - los componentes del sistema;
    - el pin común convertido en `UIImage`;
    - el color de persona;
    - `welcome_seen`;
    - `tools/brand`;
  - **actualizar** la tabla de paquetes.
- **`NAVIGATION.md`**: `Welcome` y `Entry`, y `MaintenanceHistory` fuera.
- **`CHANGELOG.md`**: la sección 2.0.0.
- **`ROADMAP.md`**: el rediseño, hecho.

## Commits (en `feature/redesign`)

1. `docs:` la spec, `design.md` y `tasks.md`.
2. `feat:` **Fase 1.** Antes de commitearla, los tests de contraste y de persona los compruebo yo; **lo
   visual, Alberto**.
3. `feat:` **Fase 2**, después de que Alberto la pruebe.
4. `feat:` **Fase 3**, igual.
5. `feat:` **Fase 4**, igual.
6. `feat:` **Fase 5**, igual.
7. `docs:` el cierre. Después, **un único PR** a `main`, con squash.

## Verificación

**Lo que compruebo yo, en cada fase:**
- `testDebugUnitTest` y `compileTestKotlinIosSimulatorArm64`, con tests nuevos en `commonTest`:
  - **el contraste**: cada par de texto y fondo de los tokens, en los dos temas, da al menos 4,5:1, o
    3:1 si es texto grande;
  - `personSlot` e `initialOf`;
  - `groupPending`;
  - la decisión de arranque: `Welcome` o `Entry`.
- `assembleDebug`, `compileKotlinIosSimulatorArm64` y `xcodebuild` en Debug.
- **Capturas en el emulador y en el simulador**, contra el lienzo, en claro y en oscuro.
  Además:
  - cambiar el tema en *Cuenta* no mueve nada (spec 023);
  - TalkBack y VoiceOver leen las chapitas y los botones.
- **Con los emuladores de Firebase**, poniendo el host solo mientras pruebo:
  - aparcar con dos usuarios, para ver el color de cada persona en los dos móviles;
  - el estado «Aparcado aquí» y «Deshacer»;
  - el carrusel, solo la primera vez;
  - cerrar sesión lleva a la entrada.
- **Un `grep` de `Color(0x` en `presentation`**, que no debe encontrar nada (criterio 2).

**Lo que prueba Alberto**, en su Xiaomi y en su iPhone, con la build release:
- el aspecto general;
- el icono y el arranque;
- los pines;
- la alarma de Android.
