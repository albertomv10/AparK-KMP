# Tasks: El rediseño visual

- **Spec**: [spec.md](spec.md)
- **Design**: [design.md](design.md)

Cada fase se commitea cuando Alberto la ha probado. Lo que verifico yo va marcado al hacerlo; lo
visual, cuando él lo confirma.

## Fase 1 — Fundamentos y marca

- [x] Las fuentes, en `composeResources/font/`: Archivo 400–800 e Inter 700. Se bajan con permiso.
- [x] `ui/theme/Tokens.kt`: las paletas clara y oscura, los radios, el espaciado y las sombras.
- [x] `AparkColors`, `AparkType`, `AparkSpacing` y `AparkElevation`, y el acceso `AparKTheme.*`.
- [x] `ColorScheme`, `Typography` y `Shapes` de Material a partir de los tokens.
- [x] Borrar `Color.kt` y `ExtraColors.kt`; los avisos pasan al estilo del lienzo.
- [x] Seis colores ajustados para el contraste, más `brandFill`; también en el lienzo.
- [x] Test de contraste de los pares de texto y fondo, en los dos temas.
- [x] Los componentes:
  - [x] `AparkButton`. `StandardAparKButton` y `StandardAparKTextButton` quedan como envoltorios con el
    aspecto nuevo, y cada fase los cambia por `AparkButton` en sus pantallas;
  - [x] `RoundIconButton` y `AparkChip`;
  - [x] `PersonAvatar` y `Plate`;
  - [x] `Tile` y `SegmentedControl`;
  - [x] `AparkRow` y `RowGroup`;
  - [x] `AparkSheet`;
  - [x] el estilo de campo de `DraftTextField`, `PasswordField` y `DateField`, con la etiqueta dentro
    (ver `design.md`: encima se perdía el nombre accesible);
  - [x] el `Snackbar`;
  - [x] la barra de pestañas.
- [x] `AparkMark` y `AparkWordmark`.
- [x] `tools/brand/render-brand.swift`, que genera los PNG y el SVG de referencia desde una sola geometría.
- [x] Android:
  - [x] el icono adaptable, con capa monocroma;
  - [x] los PNG de `mipmap-*`;
  - [x] `splash_logo.xml`.
- [x] iOS: `appstore.png` y `AdaptiveLogo`.
- [x] Versión 2.0.0 (8), en `libs.versions.toml` y `Config.xcconfig`.
- [x] `SystemBarsAppearance`: la barra de estado de Android, según el tema de la app.
- [x] Compila en Android, iOS-Kotlin y Xcode; los tests pasan.
- [x] Capturas en el emulador y el simulador, en claro y en oscuro.
- [x] **Alberto lo prueba** → commit (`e461c60`).

## Fase 2 — Mapa y aparcar

- [x] `lightMapStyleJson` y el oscuro con los tokens, aplicados en las dos plataformas.
- [x] `domain/model/Person.kt`, con `personSlot` e `initialOf` y sus tests.
- [x] El pin, en común (`drawVehiclePin`): seleccionado, los demás y en la ubicación predeterminada.
- [x] Android: `MarkerComposable` con el pin común, e `isOnPin` con sus medidas.
- [x] iOS:
  - [x] el pin como `UIImage` desde Kotlin;
  - [x] Swift pierde `markerImageAtPlace`;
  - [x] `isOnMarker` usa el tamaño de la imagen.
- [x] `VehicleCard`:
  - [x] el avatar y los chips de regulado y de «N pendientes», sobre `pendingOf`;
  - [x] los botones nuevos;
  - [x] `CardMinHeight` medido de nuevo.
- [x] «Aparcado aquí» como estado de la tarjeta, con «Deshacer» y «Hora de fin».
- [x] El logo decorativo sobre el mapa.
- [x] Fuera `cardIncidents` (spec 020) y sus tests: la tarjeta ya no pinta un icono por tipo.
- [x] Fuera los textos sin uso: `incidents_card_more`, `success_location_updated`, `home_park_here` y
  `home_park_gps`.
- [x] `DefaultPlaceScreen` y el pin central de `PlacePickerMap`.
- [x] `ParkingAlarmActivity`, con el diseño nuevo.
- [x] Sin edificios en los mapas, en las dos plataformas.
- [x] «Deshacer» ya no espera a la escritura.
- [x] Compila, los tests pasan y las capturas están hechas.
- [x] **Alberto lo prueba** → commit.

## Fase 3 — Vehículos y detalle

- [x] Las filas de `VehiclesScreen`.
- [x] `groupPending` y su test; `PendingSection` agrupada por vehículo.
- [x] `MiniMap`, con `expect` y `actual`: *lite mode* en Android y `GMSMapView` sin gestos en iOS.
- [x] El resumen del detalle y `SegmentedControl`.
- [x] Las secciones Estado, Historial (con la lista por años), Datos y Miembros.
- [x] Fuera el destino `MaintenanceHistory` y `onOpenMaintenance`.
- [x] Compila, los tests pasan y las capturas están hechas.
- [x] **Alberto lo prueba** → commit.

## Fase 4 — Hojas, formularios y cuenta

- [x] Decidir con Alberto si los campos pasan a `TextFieldState` para llevar la etiqueta encima (riesgo:
  el arreglo del teclado de iOS de la spec 029; se prueba en su iPhone). **Se queda dentro en la
  2.0.0**: Alberto probó la fase así y siguió. La migración, si se quiere, en una spec propia.

- [x] Las hojas, en `AparkSheet` a través de `AparkFormSheet`: incidencia, vencimiento, intervención
  (y su ficha), regulado e invitar, que pasa de diálogo a hoja.
- [x] Los diálogos, en `AparkDialog`: confirmar, «Hecho» y el nombre.
- [x] Las filas de vencimientos e incidencias, con «Hecho», «Resolver», «Añadir» y «Reportar».
- [x] `VehicleForm`, `AddVehicleScreen` (con el código en casillas) y `EditVehicleScreen`.
- [x] `AccountScreen`, `ChangeEmail`, `ChangePassword` y `DeleteAccount`, y la versión al pie.
- [x] Ningún `Color(0x` en `presentation`: la carrocería y la DGT, a `ui/theme/RealWorldColors.kt`.
- [x] Compila, los tests pasan y las capturas están hechas, también contra los emuladores (invitar,
  miembros, unirse con código, resolver con «Deshacer»).
- [x] **Alberto lo prueba** → commit.

## Fase 5 — Bienvenida y acceso

- [x] `welcome_seen` en `SettingsRepository`, con sus tests.
- [x] Los destinos `Welcome` y `Entry`; el arranque decide entre ellos (`startDestination`), con su test.
- [x] `goToLogin` pasa a ser `goToEntry`.
- [x] `WelcomeScreen`: tres páginas, «Saltar», «Siguiente» y «Empezar».
- [x] `EntryScreen`.
- [x] `LoginScreen` y `RegisterScreen`: los botones sociales arriba (`SocialLoginViewModel`) y la flecha atrás.
- [x] El botón de Google con sus normas; el de Apple, tras `appleSignInEnabled`.
- [x] `EmailVerificationScreen` y `ResetPasswordScreen`. Fuera Compottie.
- [x] Los textos nuevos, en español, inglés y francés.
- [x] Compila, los tests pasan y las capturas están hechas, también contra los emuladores (crear
  cuenta y su verificación, «Usar otro email», entrar y cerrar sesión a la entrada).
- [x] Ajustes tras probarla: la ubicación predeterminada, en la tarjeta del mapa (la casa) y al crear un
  vehículo, y puede quedarse sin nombre (reglas desplegadas en `apark-dev`); invitar, también junto a
  editar; «Estacionamiento regulado».
- [x] **Alberto lo prueba** → commit.

## Cierre

- [ ] `AGENTS.md`, `NAVIGATION.md`, `ROADMAP.md` y `CHANGELOG.md` (2.0.0). En `AGENTS.md`, además de lo
  del diseño:
  - mover un recurso de Android de carpeta conservando el nombre (`drawable-v24/` → `drawable/`) deja
    anticuada la fusión incremental, y el enlazado dice que no existe: `mergeDebugResources --rerun`;
  - `uiautomator dump` sirve para comprobar la accesibilidad de un campo: su etiqueta tiene que salir
    como hija del `EditText`. Un `contentDescription` en un `BasicTextField` no llega; lo que se dibuja
    en su `decorationBox`, sí (el código de «Tengo un código», fase 4);
  - los chips de elegir van con `Role.Checkbox`: con `Role.RadioButton` la opción elegida deja de
    poder pulsarse con TalkBack;
  - las hojas de formulario van en `AparkFormSheet`, que ya hace lo de la spec 029;
  - Compottie sale de la tabla de tecnologías: ya no hay animaciones Lottie;
  - Google y Apple viven en `SocialLoginViewModel`, que comparten iniciar sesión y crear cuenta;
  - `LightStatusBarIcons` cuenta cuántas pantallas lo piden: la nueva entra antes de que salga la
    vieja, y restaurar al salir dejaba los iconos oscuros sobre el azul;
  - `welcome_seen` se escribe esperando a que termine antes de navegar, porque vaciar la pila destruye
    el ViewModel y cancelaría la escritura.
- [ ] La spec, marcada como implementada.
- [ ] El PR a `main`.
