# Tasks: El rediseño visual

- **Spec**: [spec.md](spec.md)
- **Design**: [design.md](design.md)

Cada fase se commitea cuando Alberto la ha probado. Lo que verifico yo va marcado al hacerlo; lo
visual, cuando él lo confirma.

## Fase 1 — Fundamentos y marca

- [ ] Las fuentes, en `composeResources/font/`: Archivo 400–800 e Inter 700. Se bajan con permiso.
- [ ] `ui/theme/Tokens.kt`: las paletas clara y oscura, los radios, el espaciado y las sombras.
- [ ] `AparkColors`, `AparkType`, `AparkSpacing` y `AparkElevation`, y el acceso `AparkTheme.*`.
- [ ] `ColorScheme`, `Typography` y `Shapes` de Material a partir de los tokens.
- [ ] Borrar `Color.kt` y `ExtraColors.kt`, y su `success` pasa a `brand`.
- [ ] Test de contraste de los pares de texto y fondo, en los dos temas.
- [ ] Los componentes:
  - [ ] `AparkButton`, que sustituye a `StandardAparKButton` y `StandardAparKTextButton`;
  - [ ] `RoundIconButton` y `AparkChip`;
  - [ ] `PersonAvatar` y `Plate`;
  - [ ] `Tile` y `SegmentedControl`;
  - [ ] `AparkRow` y `RowGroup`;
  - [ ] `AparkSheet`;
  - [ ] el estilo de campo de `DraftTextField`, `PasswordField` y `DateField`;
  - [ ] el `Snackbar`;
  - [ ] la barra de pestañas.
- [ ] `AparkMark` y `AparkWordmark`.
- [ ] `tools/brand/`: los SVG de la marca y `render-icons.swift`.
- [ ] Android:
  - [ ] el icono adaptable, con capa monocroma;
  - [ ] los PNG de `mipmap-*`;
  - [ ] `splash_logo.xml`.
- [ ] iOS: `appstore.png` y `AdaptiveLogo`.
- [ ] Versión 2.0.0 (8), en `libs.versions.toml` y `Config.xcconfig`.
- [ ] Compila en Android, iOS-Kotlin y Xcode; los tests pasan.
- [ ] Capturas en el emulador y el simulador, en claro y en oscuro.
- [ ] **Alberto lo prueba** → commit.

## Fase 2 — Mapa y aparcar

- [ ] `lightMapStyleJson` y el oscuro con los tokens, aplicados en las dos plataformas.
- [ ] `domain/model/Person.kt`, con `personSlot` e `initialOf` y sus tests.
- [ ] El pin, en común (`drawVehiclePin`): seleccionado, los demás y en la ubicación predeterminada.
- [ ] Android: `MarkerComposable` con el pin común, e `isOnPin` con sus medidas.
- [ ] iOS:
  - [ ] el pin como `UIImage` desde Kotlin;
  - [ ] Swift pierde `markerImageAtPlace`;
  - [ ] `isOnMarker` usa el tamaño de la imagen.
- [ ] `VehicleCard`:
  - [ ] el avatar y los chips de regulado y de «N pendientes», sobre `pendingOf`;
  - [ ] los botones nuevos;
  - [ ] `CardMinHeight` medido de nuevo.
- [ ] «Aparcado aquí» como estado de la tarjeta, con «Deshacer» y «Hora de fin».
- [ ] El logo decorativo sobre el mapa.
- [ ] `DefaultPlaceScreen` y el pin central de `PlacePickerMap`.
- [ ] `ParkingAlarmActivity`, con el diseño nuevo.
- [ ] Compila, los tests pasan y las capturas están hechas.
- [ ] **Alberto lo prueba** → commit.

## Fase 3 — Vehículos y detalle

- [ ] Las filas de `VehiclesScreen`.
- [ ] `groupPending` y su test; `PendingSection` agrupada por vehículo.
- [ ] `MiniMap`, con `expect` y `actual`: *lite mode* en Android y `GMSMapView` sin gestos en iOS.
- [ ] El resumen del detalle y `SegmentedControl`.
- [ ] Las secciones Estado, Historial (con la lista por años), Datos y Miembros.
- [ ] Fuera el destino `MaintenanceHistory` y `onOpenMaintenance`.
- [ ] Compila, los tests pasan y las capturas están hechas.
- [ ] **Alberto lo prueba** → commit.

## Fase 4 — Hojas, formularios y cuenta

- [ ] Las hojas, en `AparkSheet`: incidencia, vencimiento, intervención, regulado e invitar.
- [ ] Los diálogos: `AparKConfirmDialog` e `InviteDialog`.
- [ ] `VehicleForm`, `AddVehicleScreen` y `EditVehicleScreen`.
- [ ] `AccountScreen`, `ChangeEmail`, `ChangePassword` y `DeleteAccount`.
- [ ] Ningún `Color(0x` en `presentation`.
- [ ] Compila y las capturas están hechas.
- [ ] **Alberto lo prueba** → commit.

## Fase 5 — Bienvenida y acceso

- [ ] `welcome_seen` en `SettingsRepository`.
- [ ] Los destinos `Welcome` y `Entry`; el arranque decide entre ellos, con su test.
- [ ] `goToLogin` pasa a ser `goToEntry`.
- [ ] `WelcomeScreen`: tres páginas, «Saltar», «Siguiente» y «Empezar».
- [ ] `EntryScreen`.
- [ ] `LoginScreen` y `RegisterScreen`: los botones sociales arriba y la flecha atrás.
- [ ] El botón de Google con sus normas; el de Apple, tras `appleSignInEnabled`.
- [ ] `EmailVerificationScreen` y `ResetPasswordScreen`.
- [ ] Los textos nuevos, en español, inglés y francés.
- [ ] Compila, los tests pasan y las capturas están hechas.
- [ ] **Alberto lo prueba** → commit.

## Cierre

- [ ] `AGENTS.md`, `NAVIGATION.md`, `ROADMAP.md` y `CHANGELOG.md` (2.0.0).
- [ ] La spec, marcada como implementada.
- [ ] El PR a `main`.
