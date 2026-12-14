# Tareas: El aparcamiento regulado

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md)

## Reglas

- [x] Rama de `regulatedUntil` y validación en la de aparcar
- [x] `tools/test/regulated.rules.test.ts`
- [x] Desplegar a `apark-dev`

## Dominio y datos

- [x] `LocationModel.regulatedUntil` y `RegulatedParking.kt`
- [x] `setRegulatedUntil` y `SetRegulatedUntilUseCase`
- [x] `ParkingReminderStore`
- [x] Tests

## Avisos

- [x] `ParkingReminders` y `PendingVehicleOpen`
- [x] Android: `AlarmManager`, receptores, canales, manifiesto, `MainActivity`
- [x] Android: la alarma como servicio, con «Detener», «Posponer» y pantalla completa
- [x] iOS: `UNUserNotificationCenter`, `AlarmBridge.swift`, delegado, `NSAlarmKitUsageDescription`
- [x] `NotificationPermissionHandler`
- [x] `ParkingRemindersViewModel`: la reconciliación

## Interfaz

- [x] `RegulatedParkingSheet` y su ViewModel
- [x] La tarjeta y el detalle
- [x] Textos en es · en · fr
- [x] Siembra

## Verificación

- [x] Tests de reglas, JVM e iOS; compilación de Android, iOS y Xcode
- [x] Emulador de Android y simulador de iOS con los emuladores de Firebase
- [x] Prueba de Alberto en su iPhone y su Xiaomi

## Cierre

- [x] DATA-MODEL, AGENTS y CHANGELOG
- [x] PR
