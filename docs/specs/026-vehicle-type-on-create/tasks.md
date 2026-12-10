# Tasks: pedir el tipo al crear un vehículo

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md), aprobado en modo plan

## Formulario

- [x] `VehicleFormState`: `typeRequired` y `typeError`; `reduce` no quita el tipo si es obligatorio
- [x] `toSave()` sin tipo obligatorio da `null`; `withErrors()` sustituye a `withNameError()`
- [x] `AddVehicleViewModel` y `EditVehicleViewModel` (este con `typeRequired = vehicle.type.isNotBlank()`)
- [x] `VehicleForm`: el texto de obligatorio o el error bajo los chips; la matriculación debajo de la matrícula

## Aviso de la ITV

- [x] `ItvMissing` y `RemindersUiState.itvMissing`
- [x] `RemindersSection` elige el texto según `itvMissing`

## Textos y tests

- [x] Cuatro textos nuevos en es · en · fr
- [x] `VehicleFormTest`: obligatorio, errores, no quitar el tipo
- [x] Test de `itvMissing`

## Verificación

- [x] Tests JVM y compilación de tests para iOS
- [x] `assembleDebug`, `compileKotlinIosSimulatorArm64`, `xcodebuild` Debug
- [x] Simulador de iOS y emulador de Android con los emuladores de Firebase
- [x] Prueba de Alberto

## Cierre

- [x] Spec 026 implementada; enlace desde la 025
- [x] `AGENTS.md`, `docs/PROCESS.md`, `CHANGELOG.md`
- [x] Versión 1.3.0 (5)
- [ ] PR
