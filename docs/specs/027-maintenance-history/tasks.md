# Tasks: el historial de mantenimiento de un vehículo

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md), aprobado en modo plan

## Reglas y función

- [x] `match /maintenance/{recordId}` en `firestore.rules`
- [x] `tools/test/maintenance.rules.test.ts`
- [x] Cuarta limpieza en `cleanupVehicleReferences`
- [x] Desplegar a `apark-dev`

## Dominio y datos

- [x] `MaintenanceType`, `MaintenanceRecord`, `sortedNewestFirst`, `latestKm`, `parseEuroCents`
- [x] `MaintenanceRepository` y `FirestoreMaintenanceRepository`
- [x] Casos de uso y Koin
- [x] Tests

## Interfaz

- [x] `MaintenanceViewModel`, la sección del detalle, el formulario y la hoja de una intervención
- [x] `MaintenanceHistoryScreen` y `Destiny.MaintenanceHistory`
- [x] «Kilómetros» en «Datos»
- [x] La casilla «Apuntarlo en el historial» en «Hecho»
- [x] `euroText`, iconos y textos en es · en · fr
- [x] Siembra

## Verificación

- [x] Tests de reglas, JVM e iOS; compilación de Android, iOS y Xcode
- [x] Simulador de iOS y emulador de Android con los emuladores de Firebase
- [x] Prueba de Alberto

## Cierre

- [x] DATA-MODEL, NAVIGATION, ROADMAP, AGENTS y CHANGELOG
- [ ] PR
