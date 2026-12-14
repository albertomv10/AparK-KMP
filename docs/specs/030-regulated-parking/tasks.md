# Tareas: El aparcamiento regulado

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md)

## Reglas

- [ ] Rama de `regulatedUntil` y validación en la de aparcar
- [ ] `tools/test/regulated.rules.test.ts`
- [ ] Desplegar a `apark-dev`

## Dominio y datos

- [ ] `LocationModel.regulatedUntil` y `RegulatedParking.kt`
- [ ] `setRegulatedUntil` y `SetRegulatedUntilUseCase`
- [ ] `ParkingReminderStore`
- [ ] Tests

## Avisos

- [ ] `ParkingReminders` y `PendingVehicleOpen`
- [ ] Android: `AlarmManager`, receptores, canales, manifiesto, `MainActivity`
- [ ] iOS: `UNUserNotificationCenter`, `AlarmBridge.swift`, delegado, `NSAlarmKitUsageDescription`
- [ ] `NotificationPermissionHandler`
- [ ] `ParkingRemindersViewModel`: la reconciliación

## Interfaz

- [ ] `RegulatedParkingSheet` y su ViewModel
- [ ] La tarjeta y el detalle
- [ ] Textos en es · en · fr
- [ ] Siembra

## Verificación

- [ ] Tests de reglas, JVM e iOS; compilación de Android, iOS y Xcode
- [ ] Emulador de Android y simulador de iOS con los emuladores de Firebase
- [ ] Prueba de Alberto en su iPhone y su Xiaomi

## Cierre

- [ ] DATA-MODEL, AGENTS y CHANGELOG
- [ ] PR
