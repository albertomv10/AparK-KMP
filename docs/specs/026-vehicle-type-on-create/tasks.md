# Tasks: pedir el tipo al crear un vehículo

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md), aprobado en modo plan

## Formulario

- [ ] `VehicleFormState`: `typeRequired` y `typeError`; `reduce` no quita el tipo si es obligatorio
- [ ] `toSave()` sin tipo obligatorio da `null`; `withErrors()` sustituye a `withNameError()`
- [ ] `AddVehicleViewModel` y `EditVehicleViewModel` (este con `typeRequired = vehicle.type.isNotBlank()`)
- [ ] `VehicleForm`: el texto de obligatorio o el error bajo los chips; la matriculación debajo de la matrícula

## Aviso de la ITV

- [ ] `ItvMissing` y `RemindersUiState.itvMissing`
- [ ] `RemindersSection` elige el texto según `itvMissing`

## Textos y tests

- [ ] Cuatro textos nuevos en es · en · fr
- [ ] `VehicleFormTest`: obligatorio, errores, no quitar el tipo
- [ ] Test de `itvMissing`

## Verificación

- [ ] Tests JVM y compilación de tests para iOS
- [ ] `assembleDebug`, `compileKotlinIosSimulatorArm64`, `xcodebuild` Debug
- [ ] Simulador de iOS y emulador de Android con los emuladores de Firebase
- [ ] Prueba de Alberto

## Cierre

- [ ] Spec 026 implementada; enlace desde la 025
- [ ] `AGENTS.md`, `docs/PROCESS.md`, `CHANGELOG.md`
- [ ] Versión 1.3.0 (5)
- [ ] PR
