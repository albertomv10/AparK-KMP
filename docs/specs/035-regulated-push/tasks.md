# Tasks: El fin del aparcamiento regulado, a todos los miembros

- **Spec**: [spec.md](spec.md) · **Design**: [design.md](design.md)

## Servidor
- [x] `notificationPlan.ts`: tipo `regulated`, cuándo avisar, minutos que quedan y clave
- [x] `notificationText.ts`: el texto en es, en y fr
- [x] `notifications.ts` e `index.ts`: `scheduleRegulatedNotice` y `notifyRegulatedEnd`
- [x] Tests en `tools/test/notifications.test.ts`

## Reglas
- [x] `regulatedBy` junto a `regulatedUntil`, y el interruptor `regulated`, con sus tests

## App
- [x] `regulatedBy` en el modelo, el repositorio y el caso de uso
- [x] `NotificationType.REGULATED` y su fila en *Cuenta*, en tres idiomas
- [x] Tests: `NotificationsTest`. El del caso de uso **no se ha escrito**: necesita un `FirebaseUser` de gitlive, que no se
      puede construir en los tests comunes. En su lugar se comprobó en el emulador que guarda y borra los dos campos
- [x] Versión 2.2.0 (10) en los dos sitios

## Verificación
- [x] Android, iOS (Kotlin) y Xcode compilan; tests en verde
- [x] La sección de *Cuenta* en el emulador
- [x] Reglas y funciones en `apark-dev`, con una tarea real a su hora: salió al segundo previsto, y la de la hora
      quitada no avisó. Los permisos por defecto bastaron
- [x] Alberto, con iPhone y Android en debug: el aviso llega en los dos sentidos. Con el vehículo silenciado no llegó,
      como debe

## Documentación y entrega
- [x] `AGENTS.md`, `FIREBASE.md`, `DATA-MODEL.md`, `ROADMAP.md` y `CHANGELOG.md`
- [x] PR: [#71](https://github.com/albertomv10/AparK-KMP/pull/71)
- [x] Producción: reglas y funciones, desplegadas el 2026-12-28
- [x] Producción: apps 2.2.0 distribuidas el 2026-12-29
- [ ] Producción: probar un aviso entre dos móviles
