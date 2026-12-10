# Tasks: el historial de mantenimiento de un vehículo

- **Spec**: [spec.md](spec.md) · **Diseño**: [design.md](design.md), aprobado en modo plan

## Reglas y función

- [ ] `match /maintenance/{recordId}` en `firestore.rules`
- [ ] `tools/test/maintenance.rules.test.ts`
- [ ] Cuarta limpieza en `cleanupVehicleReferences`
- [ ] Desplegar a `apark-dev`

## Dominio y datos

- [ ] `MaintenanceType`, `MaintenanceRecord`, `sortedNewestFirst`, `latestKm`, `parseEuroCents`
- [ ] `MaintenanceRepository` y `FirestoreMaintenanceRepository`
- [ ] Casos de uso y Koin
- [ ] Tests

## Interfaz

- [ ] `MaintenanceViewModel`, la sección del detalle, el formulario y la hoja de una intervención
- [ ] `MaintenanceHistoryScreen` y `Destiny.MaintenanceHistory`
- [ ] «Kilómetros» en «Datos»
- [ ] La casilla «Apuntarlo en el historial» en «Hecho»
- [ ] `euroText`, iconos y textos en es · en · fr
- [ ] Siembra

## Verificación

- [ ] Tests de reglas, JVM e iOS; compilación de Android, iOS y Xcode
- [ ] Simulador de iOS y emulador de Android con los emuladores de Firebase
- [ ] Prueba de Alberto

## Cierre

- [ ] DATA-MODEL, NAVIGATION, ROADMAP, AGENTS y CHANGELOG
- [ ] PR
